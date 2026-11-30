import 'dart:convert';
import 'dart:io';

import 'package:flutter_test/flutter_test.dart';
import 'package:learning_tracker_flutter/data/app_database.dart';
import 'package:sqflite_common_ffi/sqflite_ffi.dart';

const _planJson = '''
{
  "format": "learning-tracker-plan",
  "version": 1,
  "plan": {
    "name": "Test learning plan",
    "description": "Imported from JSON",
    "status": "ACTIVE"
  },
  "items": [
    {
      "id": "module-1",
      "type": "MODULE",
      "name": "Foundations",
      "completed": false,
      "createdAt": "2026-01-01T00:00:00.000Z",
      "children": [
        {
          "id": "topic-1",
          "type": "TOPIC",
          "name": "Net present value",
          "description": "A discounted cash-flow method.",
          "priority": "MUST",
          "completed": false,
          "createdAt": "2026-01-01T00:00:00.000Z",
          "note": {
            "format": "MARKDOWN",
            "content": "# NPV\\n\\nQ: What does NPV measure?\\nA: Discounted net cash flows."
          }
        }
      ]
    }
  ]
}
''';

void main() {
  setUpAll(() {
    sqfliteFfiInit();
    databaseFactory = databaseFactoryFfi;
  });

  late AppDatabase database;

  setUp(() async {
    database = AppDatabase(databasePath: inMemoryDatabasePath);
    await database.open();
  });

  tearDown(() async {
    await database.close();
  });

  test(
    'imports nested plan content and derives notes and flashcards',
    () async {
      await database.importPlanJson(_planJson);

      final plans = await database.plans();
      expect(plans, hasLength(1));
      expect(plans.single.name, 'Test learning plan');
      expect(plans.single.topicCount, 1);

      final tree = await database.tree(plans.single.id);
      expect(tree.single.name, 'Foundations');
      expect(tree.single.children.single.name, 'Net present value');
      expect(tree.single.children.single.hasNotes, isTrue);
      expect(tree.single.children.single.flashcardCount, 1);
      expect(await database.dueCards(), hasLength(1));

      final changes = await database.db.query('sync_change');
      expect(
        changes.map((row) => row['entity']),
        containsAll(['plan', 'item', 'note']),
      );
    },
  );

  test(
    'mark-read is independent from completion and note edits reset read state',
    () async {
      await database.importPlanJson(_planJson);
      final topic = (await database.tree(1)).single.children.single;

      expect(await database.isRead(topic.id), isFalse);
      await database.markRead(topic.id);
      expect(await database.isRead(topic.id), isTrue);
      await database.setCompleted(topic.id, true);
      expect(await database.isRead(topic.id), isTrue);

      await database.saveNote(topic.id, '# Revised note', 'MARKDOWN');
      expect(await database.isRead(topic.id), isFalse);
      expect((await database.item(topic.id))!.completed, isTrue);
      expect(
        (await database.db.query(
          'item_review',
          where: 'item_id = ?',
          whereArgs: [topic.id],
        )),
        hasLength(1),
      );
    },
  );

  test(
    'exports the imported hierarchy and rejects malformed JSON atomically',
    () async {
      await database.importPlanJson(_planJson);
      final exported = await database.exportPlan(1);
      expect(exported['format'], 'learning-tracker-plan');
      expect(exported['version'], 1);
      expect((exported['items'] as List).single['name'], 'Foundations');

      await expectLater(
        database.importPlanJson(jsonEncode({'format': 'unknown'})),
        throwsA(isA<FormatException>()),
      );
      expect(await database.plans(), hasLength(1));
    },
  );

  test('retiring a flashcard removes it from due reviews', () async {
    await database.importPlanJson(_planJson);
    final card = (await database.dueCards()).single;

    await database.retireCard(card['id'] as int);

    expect(await database.dueCards(), isEmpty);
    expect(
      await database.db.query(
        'flashcard',
        where: 'id = ?',
        whereArgs: [card['id']],
      ),
      hasLength(1),
    );
  });

  test(
    'forgotten flashcards move behind cards not yet reviewed today',
    () async {
      final plan = jsonDecode(_planJson) as Map<String, dynamic>;
      final root = (plan['items'] as List).single as Map<String, dynamic>;
      (root['children'] as List).add({
        'id': 'topic-2',
        'type': 'TOPIC',
        'name': 'Discount rate',
        'completed': false,
        'createdAt': '2026-01-01T00:00:00.000Z',
        'note': {'format': 'MARKDOWN', 'content': 'Q: What is it?\nA: A rate.'},
      });
      await database.importPlanJson(jsonEncode(plan));
      final cards = await database.dueCards();
      expect(cards, hasLength(2));

      await database.reviewCard(cards.first['id'] as int, false);

      expect((await database.dueCards()).first['id'], cards.last['id']);
    },
  );

  test('completed focus timer logs time against its topic', () async {
    await database.importPlanJson(_planJson);
    final topic = (await database.tree(1)).single.children.single;
    await database.startPomodoro(topic.id, topic.name, minutes: 1);
    final timer = await database.pomodoro();

    final completed = await database.finishPomodoroIfDue(
      nowEpochMilliseconds: timer!['endsAt'] as int,
    );

    expect(completed?['itemId'], topic.id);
    expect(await database.minutesForItem(topic.id), 1);
    expect(await database.pomodoro(), isNull);
  });

  test('creates a complete SQLite backup that can be reopened', () async {
    await database.importPlanJson(_planJson);
    final directory = await Directory.systemTemp.createTemp(
      'learning-tracker-test-',
    );
    final path = '${directory.path}${Platform.pathSeparator}backup.db';

    try {
      await database.backupTo(path);
      final backup = await databaseFactory.openDatabase(path);
      try {
        expect(await backup.query('learning_plan'), hasLength(1));
        expect(await backup.query('item_note'), hasLength(1));
      } finally {
        await backup.close();
      }
    } finally {
      await directory.delete(recursive: true);
    }
  });
}
