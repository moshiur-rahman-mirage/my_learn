import 'dart:convert';

import 'package:crypto/crypto.dart';
import 'package:flutter/foundation.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';
import 'package:sqflite/sqflite.dart';
import 'package:uuid/uuid.dart';

import 'models.dart';

class AppDatabase {
  AppDatabase({this.databasePath});

  Database? _db;
  final String? databasePath;
  final ValueNotifier<int> revision = ValueNotifier<int>(0);
  final Uuid _uuid = const Uuid();

  Database get db {
    final value = _db;
    if (value == null) throw StateError('Database has not been opened.');
    return value;
  }

  Future<void> open() async {
    if (_db != null) return;
    final path =
        databasePath ??
        p.join(
          (await getApplicationDocumentsDirectory()).path,
          'learning-tracker.db',
        );
    _db = await openDatabase(
      path,
      version: 2,
      onConfigure: (database) async =>
          database.execute('PRAGMA foreign_keys = ON'),
      onCreate: (database, version) async {
        await database.execute('''
          CREATE TABLE learning_plan (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            external_id TEXT NOT NULL UNIQUE,
            name TEXT NOT NULL COLLATE NOCASE UNIQUE,
            description TEXT,
            status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ARCHIVED')),
            target_date TEXT,
            version INTEGER NOT NULL DEFAULT 0,
            created_at TEXT NOT NULL,
            updated_at TEXT NOT NULL
          )
        ''');
        await database.execute('''
          CREATE TABLE learning_item (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            external_id TEXT NOT NULL UNIQUE,
            plan_id INTEGER NOT NULL REFERENCES learning_plan(id) ON DELETE CASCADE,
            parent_id INTEGER REFERENCES learning_item(id) ON DELETE CASCADE,
            item_type TEXT NOT NULL CHECK (item_type IN ('MODULE', 'TOPIC')),
            name TEXT NOT NULL,
            description TEXT,
            priority TEXT,
            is_completed INTEGER NOT NULL DEFAULT 0,
            completed_at TEXT,
            display_order INTEGER NOT NULL DEFAULT 0,
            version INTEGER NOT NULL DEFAULT 0,
            created_at TEXT NOT NULL,
            updated_at TEXT NOT NULL
          )
        ''');
        await database.execute(
          'CREATE INDEX ix_item_plan_parent_order ON learning_item(plan_id, parent_id, display_order)',
        );
        await database.execute('''
          CREATE TABLE item_note (
            item_id INTEGER PRIMARY KEY REFERENCES learning_item(id) ON DELETE CASCADE,
            content TEXT NOT NULL,
            format TEXT NOT NULL CHECK (format IN ('HTML', 'MARKDOWN')),
            updated_at TEXT NOT NULL
          )
        ''');
        await database.execute('''
          CREATE TABLE item_review (
            item_id INTEGER PRIMARY KEY REFERENCES learning_item(id) ON DELETE CASCADE,
            stage INTEGER NOT NULL DEFAULT 0,
            due_on TEXT NOT NULL,
            last_reviewed_at TEXT
          )
        ''');
        await database.execute('''
          CREATE TABLE flashcard (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            item_id INTEGER NOT NULL REFERENCES learning_item(id) ON DELETE CASCADE,
            card_key TEXT NOT NULL,
            question TEXT NOT NULL,
            answer TEXT NOT NULL,
            position INTEGER NOT NULL DEFAULT 0,
            stage INTEGER NOT NULL DEFAULT 0,
            due_on TEXT NOT NULL,
            last_reviewed_at TEXT,
            created_at TEXT NOT NULL,
            UNIQUE(item_id, card_key)
          )
        ''');
        await database.execute('''
          CREATE TABLE time_log (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            external_id TEXT NOT NULL UNIQUE,
            item_id INTEGER NOT NULL REFERENCES learning_item(id) ON DELETE CASCADE,
            minutes INTEGER NOT NULL,
            logged_at TEXT NOT NULL
          )
        ''');
        await database.execute('''
          CREATE TABLE item_link (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            external_id TEXT NOT NULL UNIQUE,
            item_id INTEGER NOT NULL REFERENCES learning_item(id) ON DELETE CASCADE,
            url TEXT NOT NULL,
            title TEXT,
            display_order INTEGER NOT NULL DEFAULT 0,
            created_at TEXT NOT NULL
          )
        ''');
        await database.execute('''
          CREATE TABLE tag (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL COLLATE NOCASE UNIQUE
          )
        ''');
        await database.execute('''
          CREATE TABLE item_tag (
            item_id INTEGER NOT NULL REFERENCES learning_item(id) ON DELETE CASCADE,
            tag_id INTEGER NOT NULL REFERENCES tag(id) ON DELETE CASCADE,
            PRIMARY KEY(item_id, tag_id)
          )
        ''');
        await database.execute('''
          CREATE TABLE item_confidence (
            item_id INTEGER PRIMARY KEY REFERENCES learning_item(id) ON DELETE CASCADE,
            level INTEGER NOT NULL CHECK(level BETWEEN 1 AND 5),
            rated_at TEXT NOT NULL
          )
        ''');
        await database.execute('''
          CREATE TABLE app_meta (
            key TEXT PRIMARY KEY,
            value TEXT NOT NULL
          )
        ''');
        await database.execute('''
          CREATE TABLE sync_change (
            seq INTEGER PRIMARY KEY AUTOINCREMENT,
            entity TEXT NOT NULL,
            key TEXT NOT NULL,
            changed_at TEXT NOT NULL,
            deleted INTEGER NOT NULL DEFAULT 0,
            origin TEXT,
            UNIQUE(entity, key)
          )
        ''');
        await database.execute('''
          CREATE TABLE sync_device (
            device_id TEXT PRIMARY KEY,
            name TEXT,
            last_sync_at TEXT NOT NULL
          )
        ''');
        await _createSyncTriggers(database);
      },
      onUpgrade: (database, oldVersion, newVersion) async {
        if (oldVersion < 2) {
          await database.execute(
            'ALTER TABLE learning_plan ADD COLUMN version INTEGER NOT NULL DEFAULT 0',
          );
          await database.execute(
            'ALTER TABLE learning_item ADD COLUMN version INTEGER NOT NULL DEFAULT 0',
          );
        }
      },
    );
  }

  Future<void> close() async {
    final current = _db;
    _db = null;
    await current?.close();
  }

  Future<void> _createSyncTriggers(DatabaseExecutor database) async {
    const changedAt = "strftime('%Y-%m-%dT%H:%M:%fZ', 'now')";
    const shouldLog =
        "COALESCE((SELECT value FROM app_meta WHERE key = 'sync_suppress'), '0') <> '1'";
    final triggers = [
      '''
      CREATE TRIGGER sync_plan_insert AFTER INSERT ON learning_plan
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        VALUES('plan', NEW.external_id, $changedAt, 0);
      END
      ''',
      '''
      CREATE TRIGGER sync_plan_update AFTER UPDATE ON learning_plan
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        VALUES('plan', NEW.external_id, $changedAt, 0);
      END
      ''',
      '''
      CREATE TRIGGER sync_plan_delete AFTER DELETE ON learning_plan
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        VALUES('plan', OLD.external_id, $changedAt, 1);
      END
      ''',
      '''
      CREATE TRIGGER sync_item_insert AFTER INSERT ON learning_item
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        VALUES('item', NEW.external_id, $changedAt, 0);
      END
      ''',
      '''
      CREATE TRIGGER sync_item_update AFTER UPDATE ON learning_item
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        VALUES('item', NEW.external_id, $changedAt, 0);
      END
      ''',
      '''
      CREATE TRIGGER sync_item_delete AFTER DELETE ON learning_item
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        VALUES('item', OLD.external_id, $changedAt, 1);
      END
      ''',
      '''
      CREATE TRIGGER sync_note_insert AFTER INSERT ON item_note
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        SELECT 'note', i.external_id, $changedAt, 0 FROM learning_item i WHERE i.id = NEW.item_id;
      END
      ''',
      '''
      CREATE TRIGGER sync_note_update AFTER UPDATE ON item_note
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        SELECT 'note', i.external_id, $changedAt, 0 FROM learning_item i WHERE i.id = NEW.item_id;
      END
      ''',
      '''
      CREATE TRIGGER sync_note_delete AFTER DELETE ON item_note
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        SELECT 'note', i.external_id, $changedAt, 1 FROM learning_item i WHERE i.id = OLD.item_id;
      END
      ''',
      '''
      CREATE TRIGGER sync_review_insert AFTER INSERT ON item_review
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        SELECT 'review', i.external_id, $changedAt, 0 FROM learning_item i WHERE i.id = NEW.item_id;
      END
      ''',
      '''
      CREATE TRIGGER sync_review_update AFTER UPDATE ON item_review
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        SELECT 'review', i.external_id, $changedAt, 0 FROM learning_item i WHERE i.id = NEW.item_id;
      END
      ''',
      '''
      CREATE TRIGGER sync_review_delete AFTER DELETE ON item_review
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        SELECT 'review', i.external_id, $changedAt, 1 FROM learning_item i WHERE i.id = OLD.item_id;
      END
      ''',
      '''
      CREATE TRIGGER sync_confidence_insert AFTER INSERT ON item_confidence
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        SELECT 'confidence', i.external_id, $changedAt, 0 FROM learning_item i WHERE i.id = NEW.item_id;
      END
      ''',
      '''
      CREATE TRIGGER sync_confidence_update AFTER UPDATE ON item_confidence
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        SELECT 'confidence', i.external_id, $changedAt, 0 FROM learning_item i WHERE i.id = NEW.item_id;
      END
      ''',
      '''
      CREATE TRIGGER sync_confidence_delete AFTER DELETE ON item_confidence
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        SELECT 'confidence', i.external_id, $changedAt, 1 FROM learning_item i WHERE i.id = OLD.item_id;
      END
      ''',
      '''
      CREATE TRIGGER sync_link_insert AFTER INSERT ON item_link
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        VALUES('link', NEW.external_id, $changedAt, 0);
      END
      ''',
      '''
      CREATE TRIGGER sync_link_update AFTER UPDATE ON item_link
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        VALUES('link', NEW.external_id, $changedAt, 0);
      END
      ''',
      '''
      CREATE TRIGGER sync_link_delete AFTER DELETE ON item_link
      WHEN $shouldLog AND EXISTS(SELECT 1 FROM learning_item WHERE id = OLD.item_id) BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        VALUES('link', OLD.external_id, $changedAt, 1);
      END
      ''',
      '''
      CREATE TRIGGER sync_time_insert AFTER INSERT ON time_log
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        VALUES('timeLog', NEW.external_id, $changedAt, 0);
      END
      ''',
      '''
      CREATE TRIGGER sync_time_update AFTER UPDATE ON time_log
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        VALUES('timeLog', NEW.external_id, $changedAt, 0);
      END
      ''',
      '''
      CREATE TRIGGER sync_time_delete AFTER DELETE ON time_log
      WHEN $shouldLog AND EXISTS(SELECT 1 FROM learning_item WHERE id = OLD.item_id) BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        VALUES('timeLog', OLD.external_id, $changedAt, 1);
      END
      ''',
      '''
      CREATE TRIGGER sync_tag_insert AFTER INSERT ON item_tag
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        SELECT 'itemTag', i.external_id || '|' || lower(t.name), $changedAt, 0
        FROM learning_item i, tag t WHERE i.id = NEW.item_id AND t.id = NEW.tag_id;
      END
      ''',
      '''
      CREATE TRIGGER sync_tag_delete AFTER DELETE ON item_tag
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        SELECT 'itemTag', i.external_id || '|' || lower(t.name), $changedAt, 1
        FROM learning_item i, tag t WHERE i.id = OLD.item_id AND t.id = OLD.tag_id;
      END
      ''',
      '''
      CREATE TRIGGER sync_flashcard_update AFTER UPDATE OF stage, due_on, last_reviewed_at ON flashcard
      WHEN $shouldLog BEGIN
        INSERT OR REPLACE INTO sync_change(entity, key, changed_at, deleted)
        SELECT 'flashcard', i.external_id || '|' || NEW.card_key, $changedAt, 0
        FROM learning_item i WHERE i.id = NEW.item_id;
      END
      ''',
    ];
    for (final trigger in triggers) {
      await database.execute(trigger);
    }
  }

  void changed() => revision.value++;

  Future<List<LearningPlan>> plans({bool includeArchived = true}) async {
    final rows = await db.rawQuery(
      '''
      SELECT p.id, p.external_id, p.name, p.description, p.status, p.target_date, p.version,
        SUM(CASE WHEN i.item_type = 'TOPIC' AND NOT EXISTS
          (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id) THEN 1 ELSE 0 END) AS topic_count,
        SUM(CASE WHEN i.item_type = 'TOPIC' AND i.is_completed = 1 AND NOT EXISTS
          (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id) THEN 1 ELSE 0 END) AS completed_count
      FROM learning_plan p LEFT JOIN learning_item i ON i.plan_id = p.id
      WHERE (? = 1 OR p.status = 'ACTIVE')
      GROUP BY p.id ORDER BY p.status, lower(p.name)
    ''',
      [includeArchived ? 1 : 0],
    );
    return rows
        .map(
          (row) => LearningPlan(
            id: row['id'] as int,
            externalId: row['external_id'] as String,
            name: row['name'] as String,
            description: row['description'] as String?,
            status: row['status'] as String,
            targetDate: row['target_date'] as String?,
            version: row['version'] as int,
            topicCount: (row['topic_count'] as int?) ?? 0,
            completedCount: (row['completed_count'] as int?) ?? 0,
          ),
        )
        .toList();
  }

  Future<LearningPlan?> plan(int id) async {
    final list = await plans();
    for (final value in list) {
      if (value.id == id) return value;
    }
    return null;
  }

  Future<List<LearningItem>> tree(int planId) async {
    final rows = await db.rawQuery(
      '''
      SELECT i.*,
        EXISTS (
          SELECT 1 FROM item_note n
          WHERE n.item_id = i.id AND length(trim(n.content)) > 0
        ) AS has_notes,
        (SELECT COUNT(*) FROM flashcard f WHERE f.item_id = i.id) AS flashcard_count
      FROM learning_item i
      WHERE i.plan_id = ?
      ORDER BY i.display_order, i.id
      ''',
      [planId],
    );
    final children = <int?, List<Map<String, Object?>>>{};
    for (final row in rows) {
      children.putIfAbsent(row['parent_id'] as int?, () => []).add(row);
    }
    List<LearningItem> build(int? parentId) => (children[parentId] ?? [])
        .map((row) => LearningItem.fromMap(row, build(row['id'] as int)))
        .toList();
    return build(null);
  }

  Future<LearningItem?> item(int id) async {
    final rows = await db.query(
      'learning_item',
      where: 'id = ?',
      whereArgs: [id],
      limit: 1,
    );
    if (rows.isEmpty) return null;
    final row = rows.first;
    final descendants = await db.query(
      'learning_item',
      where: 'plan_id = ?',
      whereArgs: [row['plan_id']],
    );
    final byParent = <int?, List<Map<String, Object?>>>{};
    for (final child in descendants) {
      byParent.putIfAbsent(child['parent_id'] as int?, () => []).add(child);
    }
    List<LearningItem> build(Map<String, Object?> current) {
      final id = current['id'] as int;
      return (byParent[id] ?? [])
          .map((child) => LearningItem.fromMap(child, build(child)))
          .toList();
    }

    return LearningItem.fromMap(row, build(row));
  }

  Future<Map<String, Object?>?> note(int itemId) async {
    final rows = await db.query(
      'item_note',
      where: 'item_id = ?',
      whereArgs: [itemId],
      limit: 1,
    );
    return rows.isEmpty ? null : rows.first;
  }

  Future<bool> isRead(int itemId) async {
    final current = await note(itemId);
    if (current == null) return false;
    final seen =
        await meta('short_read_seen_$itemId') ?? await meta('read:$itemId');
    return seen == current['updated_at'];
  }

  Future<void> markRead(int itemId) async {
    final current = await note(itemId);
    if (current == null) return;
    final updatedAt = current['updated_at'] as String;
    await setMeta('read:$itemId', updatedAt);
    await setMeta('short_read_seen_$itemId', updatedAt);
    changed();
  }

  Future<void> saveNote(int itemId, String content, String format) async {
    final trimmed = content.trim();
    await db.transaction((txn) async {
      if (trimmed.isEmpty) {
        await txn.delete(
          'item_note',
          where: 'item_id = ?',
          whereArgs: [itemId],
        );
        await txn.delete(
          'flashcard',
          where: 'item_id = ?',
          whereArgs: [itemId],
        );
        await txn.delete(
          'app_meta',
          where: 'key IN (?, ?)',
          whereArgs: ['read:$itemId', 'short_read_seen_$itemId'],
        );
        return;
      }
      final now = DateTime.now().toUtc().toIso8601String();
      await txn.insert('item_note', {
        'item_id': itemId,
        'content': content,
        'format': format,
        'updated_at': now,
      }, conflictAlgorithm: ConflictAlgorithm.replace);
      await syncFlashcardsFromNote(txn, itemId, content, format, now);
    });
    changed();
  }

  Future<void> syncFlashcardsFromNote(
    Transaction txn,
    int itemId,
    String content,
    String format,
    String now,
  ) async {
    final normalizedContent = format == 'HTML'
        ? content
              .replaceAll(
                RegExp(
                  r'<br\s*/?>|</(?:p|div|li|h[1-6])>',
                  caseSensitive: false,
                ),
                '\n',
              )
              .replaceAll(RegExp(r'<[^>]*>'), '')
              .replaceAll('&nbsp;', ' ')
        : content;
    final lines = normalizedContent.replaceAll('\r\n', '\n').split('\n');
    final cards = <Map<String, String>>[];
    String? question;
    final answer = <String>[];
    void add() {
      if (question == null || answer.isEmpty) return;
      final q = question.trim();
      final a = answer.join('\n').trim();
      if (q.isEmpty ||
          a.isEmpty ||
          cards.any(
            (card) => card['question']!.toLowerCase() == q.toLowerCase(),
          )) {
        return;
      }
      cards.add({'question': q, 'answer': a});
    }

    for (final raw in lines) {
      final line = raw.trim();
      final q = RegExp(
        r'^(?:[-*+]\s*)?(?:\*\*)?Q(?:\*\*)?\s*[:：]\s*(.*)$',
        caseSensitive: false,
      ).firstMatch(line);
      final a = RegExp(
        r'^(?:[-*+]\s*)?(?:\*\*)?A(?:\*\*)?\s*[:：]\s*(.*)$',
        caseSensitive: false,
      ).firstMatch(line);
      if (q != null) {
        add();
        question = q.group(1) ?? '';
        answer.clear();
      } else if (a != null && question != null && answer.isEmpty) {
        answer.add(a.group(1) ?? '');
      } else if (line.isEmpty) {
        add();
        question = null;
        answer.clear();
      } else if (question != null) {
        answer.add(raw);
      }
    }
    add();
    final existing = await txn.query(
      'flashcard',
      where: 'item_id = ?',
      whereArgs: [itemId],
    );
    final retained = <String>{};
    for (var index = 0; index < cards.length && index < 300; index++) {
      final card = cards[index];
      final key = sha256
          .convert(
            utf8.encode(
              card['question']!.trim().toLowerCase().replaceAll(
                RegExp(r'\s+'),
                ' ',
              ),
            ),
          )
          .toString()
          .substring(0, 24);
      retained.add(key);
      final old = existing.where((row) => row['card_key'] == key).firstOrNull;
      if (old == null) {
        await txn.insert('flashcard', {
          'item_id': itemId,
          'card_key': key,
          'question': card['question'],
          'answer': card['answer'],
          'position': index,
          'stage': 0,
          'due_on': _day(DateTime.now()),
          'created_at': now,
        });
      } else {
        await txn.update(
          'flashcard',
          {
            'question': card['question'],
            'answer': card['answer'],
            'position': index,
          },
          where: 'id = ?',
          whereArgs: [old['id']],
        );
      }
    }
    for (final old in existing) {
      if (!retained.contains(old['card_key'])) {
        await txn.delete('flashcard', where: 'id = ?', whereArgs: [old['id']]);
      }
    }
  }

  Future<void> setCompleted(int itemId, bool completed) async {
    final row = (await db.query(
      'learning_item',
      where: 'id = ?',
      whereArgs: [itemId],
      limit: 1,
    )).firstOrNull;
    if (row == null) throw StateError('Topic no longer exists.');
    if (row['item_type'] != 'TOPIC') {
      throw StateError('Only topics can be marked done.');
    }
    final child = await db.query(
      'learning_item',
      columns: ['id'],
      where: 'parent_id = ?',
      whereArgs: [itemId],
      limit: 1,
    );
    if (child.isNotEmpty) {
      throw StateError('Only leaf topics can be marked done.');
    }
    await db.transaction((txn) async {
      final now = DateTime.now().toUtc().toIso8601String();
      await txn.update(
        'learning_item',
        {
          'is_completed': completed ? 1 : 0,
          'completed_at': completed ? now : null,
          'version': (row['version'] as int? ?? 0) + 1,
          'updated_at': now,
        },
        where: 'id = ?',
        whereArgs: [itemId],
      );
      await txn.rawUpdate(
        'UPDATE learning_plan SET updated_at = ? WHERE id = ?',
        [now, row['plan_id']],
      );
      if (completed) {
        await txn.insert('item_review', {
          'item_id': itemId,
          'stage': 0,
          'due_on': _day(DateTime.now().add(const Duration(days: 1))),
        }, conflictAlgorithm: ConflictAlgorithm.replace);
      } else {
        await txn.delete(
          'item_review',
          where: 'item_id = ?',
          whereArgs: [itemId],
        );
      }
    });
    changed();
  }

  Future<List<Map<String, Object?>>> search(String query) async {
    final terms = query
        .trim()
        .toLowerCase()
        .split(RegExp(r'\s+'))
        .where((term) => term.isNotEmpty)
        .toList();
    if (terms.isEmpty) return [];
    final predicates = terms
        .map(
          (_) => "(lower(i.name) LIKE ? ESCAPE '\\' OR lower(COALESCE(i.description, '')) LIKE ? ESCAPE '\\' OR lower(COALESCE(n.content, '')) LIKE ? ESCAPE '\\')",
        )
        .join(' AND ');
    final args = <Object?>[];
    for (final term in terms) {
      final escaped = term
          .replaceAll(r'\', r'\\')
          .replaceAll('%', r'\%')
          .replaceAll('_', r'\_');
      final value = '%$escaped%';
      args.addAll([value, value, value]);
    }
    final rows = await db.rawQuery('''
      SELECT i.id, i.plan_id, i.name, i.description, i.item_type, i.is_completed,
        p.name AS plan_name, p.status AS plan_status, n.content AS note_content,
        n.format AS note_format
      FROM learning_item i
      JOIN learning_plan p ON p.id = i.plan_id
      LEFT JOIN item_note n ON n.item_id = i.id
      WHERE $predicates
      ORDER BY CASE p.status WHEN 'ACTIVE' THEN 0 ELSE 1 END,
        lower(p.name), i.display_order, lower(i.name)
      LIMIT 100
    ''', args);
    final result = <Map<String, Object?>>[];
    for (final row in rows) {
      final path = await itemPath(row['id'] as int);
      result.add({...row, 'path': path});
    }
    return result;
  }

  Future<String> itemPath(int itemId) async {
    final rows = await db.rawQuery(
      '''
      WITH RECURSIVE ancestors(id, parent_id, name, depth) AS (
        SELECT id, parent_id, name, 0 FROM learning_item WHERE id = ?
        UNION ALL
        SELECT parent.id, parent.parent_id, parent.name, ancestors.depth + 1
        FROM learning_item parent JOIN ancestors ON parent.id = ancestors.parent_id
      )
      SELECT name FROM ancestors WHERE depth > 0 ORDER BY depth DESC
      ''',
      [itemId],
    );
    return rows.map((row) => row['name'] as String).join(' › ');
  }

  Future<List<Map<String, Object?>>> unreadNotes() async {
    final rows = await db.rawQuery('''
      SELECT i.id, i.name, i.plan_id, p.name AS plan_name,
        parent.name AS parent_name, n.content, n.format, n.updated_at
      FROM learning_item i JOIN item_note n ON n.item_id = i.id
      JOIN learning_plan p ON p.id = i.plan_id
      LEFT JOIN learning_item parent ON parent.id = i.parent_id
      WHERE p.status = 'ACTIVE'
        AND i.item_type = 'TOPIC'
        AND NOT EXISTS (SELECT 1 FROM learning_item child WHERE child.parent_id = i.id)
        AND (SELECT value FROM app_meta WHERE key = 'short_read_plan_enabled_' || p.id) IS NOT '0'
      ORDER BY lower(p.name), i.display_order
    ''');
    final result = <Map<String, Object?>>[];
    for (final row in rows) {
      final readAt =
          await meta('short_read_seen_${row['id']}') ??
          await meta('read:${row['id']}');
      if (readAt != row['updated_at']) result.add(row);
    }
    return result;
  }

  Future<List<Map<String, Object?>>> dueCards() => db
      .rawQuery(
        '''
    SELECT f.*, i.name AS item_name, p.name AS plan_name
    FROM flashcard f JOIN learning_item i ON i.id = f.item_id
    JOIN learning_plan p ON p.id = i.plan_id
    WHERE p.status = 'ACTIVE' AND f.due_on <= ?
    ORDER BY f.due_on, f.last_reviewed_at, f.position LIMIT 200
  ''',
        [_day(DateTime.now())],
      )
      .then((cards) async {
        final retired = await _retiredCardKeys();
        return cards.where((card) {
          final key = '${card['item_id']}:${card['card_key']}';
          return !retired.contains(key);
        }).toList();
      });

  Future<List<Map<String, Object?>>> dueReviews() => db.rawQuery(
    '''
    SELECT r.item_id, r.stage, r.due_on, i.name, p.name AS plan_name,
      (SELECT parent.name FROM learning_item parent WHERE parent.id = i.parent_id) AS parent_name
    FROM item_review r
    JOIN learning_item i ON i.id = r.item_id
    JOIN learning_plan p ON p.id = i.plan_id
    WHERE p.status = 'ACTIVE' AND r.due_on <= ?
    ORDER BY r.due_on, lower(p.name), i.display_order
    LIMIT 100
  ''',
    [_day(DateTime.now())],
  );

  Future<void> reviewTopic(int itemId, bool remembered) async {
    final rows = await db.query(
      'item_review',
      columns: ['stage'],
      where: 'item_id = ?',
      whereArgs: [itemId],
      limit: 1,
    );
    if (rows.isEmpty) throw StateError('No review is due for this topic.');
    const intervals = [1, 7, 30];
    final currentStage = rows.first['stage'] as int;
    final nextStage = remembered ? currentStage + 1 : 0;
    if (nextStage >= intervals.length) {
      await db.delete('item_review', where: 'item_id = ?', whereArgs: [itemId]);
    } else {
      final due = DateTime.now().add(
        Duration(days: intervals[remembered ? nextStage : 0]),
      );
      await db.update(
        'item_review',
        {
          'stage': nextStage,
          'due_on': _day(due),
          'last_reviewed_at': DateTime.now().toUtc().toIso8601String(),
        },
        where: 'item_id = ?',
        whereArgs: [itemId],
      );
    }
    changed();
  }

  Future<void> reviewCard(int cardId, bool remembered) async {
    final rows = await db.query(
      'flashcard',
      columns: ['stage'],
      where: 'id = ?',
      whereArgs: [cardId],
      limit: 1,
    );
    if (rows.isEmpty) throw StateError('Flashcard no longer exists.');
    final stage = remembered ? (rows.first['stage'] as int) + 1 : 0;
    const intervals = [1, 3, 7, 14, 30, 60, 120];
    final due = DateTime.now().add(
      Duration(
        days: remembered
            ? intervals[(stage - 1).clamp(0, intervals.length - 1)]
            : 0,
      ),
    );
    await db.update(
      'flashcard',
      {
        'stage': stage,
        'due_on': _day(due),
        'last_reviewed_at': DateTime.now().toUtc().toIso8601String(),
      },
      where: 'id = ?',
      whereArgs: [cardId],
    );
    changed();
  }

  Future<String?> meta(String key) async {
    final rows = await db.query(
      'app_meta',
      columns: ['value'],
      where: 'key = ?',
      whereArgs: [key],
      limit: 1,
    );
    return rows.isEmpty ? null : rows.first['value'] as String;
  }

  Future<void> setMeta(String key, String value) => db.insert('app_meta', {
    'key': key,
    'value': value,
  }, conflictAlgorithm: ConflictAlgorithm.replace);

  Future<int?> lastReadItem() async {
    final value = await meta('last_read_item');
    final id = value == null ? null : int.tryParse(value);
    if (id == null) return null;
    final rows = await db.query(
      'learning_item',
      columns: ['id'],
      where: 'id = ?',
      whereArgs: [id],
      limit: 1,
    );
    return rows.isEmpty ? null : id;
  }

  Future<void> rememberReading(int itemId) async {
    await setMeta('last_read_item', '$itemId');
    changed();
  }

  Future<bool> isShortReadPlanIncluded(int planId) async =>
      await meta('short_read_plan_enabled_$planId') != '0';

  Future<void> setShortReadPlanIncluded(int planId, bool included) async {
    await setMeta('short_read_plan_enabled_$planId', included ? '1' : '0');
    changed();
  }

  Future<Set<String>> _retiredCardKeys() async {
    final value = await meta('retired_flashcards');
    if (value == null) return <String>{};
    final decoded = jsonDecode(value);
    if (decoded is! List || decoded.any((entry) => entry is! String)) {
      throw const FormatException('Retired flashcard data is invalid.');
    }
    return decoded.cast<String>().toSet();
  }

  Future<void> retireCard(int cardId) async {
    final rows = await db.query(
      'flashcard',
      columns: ['item_id', 'card_key'],
      where: 'id = ?',
      whereArgs: [cardId],
      limit: 1,
    );
    if (rows.isEmpty) throw StateError('Flashcard no longer exists.');
    final key = '${rows.first['item_id']}:${rows.first['card_key']}';
    final retired = await _retiredCardKeys();
    retired.add(key);
    await setMeta('retired_flashcards', jsonEncode(retired.toList()));
    changed();
  }

  Future<List<String>> allTags() async {
    final rows = await db.query(
      'tag',
      columns: ['name'],
      orderBy: 'lower(name)',
    );
    return rows.map((row) => row['name'] as String).toList();
  }

  Future<List<String>> tagsForItem(int itemId) async {
    final rows = await db.rawQuery(
      '''
      SELECT t.name FROM tag t JOIN item_tag it ON it.tag_id = t.id
      WHERE it.item_id = ? ORDER BY lower(t.name)
      ''',
      [itemId],
    );
    return rows.map((row) => row['name'] as String).toList();
  }

  Future<void> setTags(int itemId, List<String> names) async {
    final normalized = <String, String>{};
    for (final raw in names) {
      var name = raw.trim().replaceAll(RegExp(r'\s+'), ' ');
      if (name.startsWith('#')) name = name.substring(1).trim();
      if (name.isEmpty) continue;
      if (name.length > 40) {
        throw ArgumentError('A tag cannot be longer than 40 characters.');
      }
      normalized.putIfAbsent(name.toLowerCase(), () => name);
    }
    if (normalized.length > 20) {
      throw ArgumentError('An item can have at most 20 tags.');
    }
    await db.transaction((txn) async {
      final item = await txn.query(
        'learning_item',
        columns: ['plan_id'],
        where: 'id = ?',
        whereArgs: [itemId],
        limit: 1,
      );
      if (item.isEmpty) throw StateError('This item no longer exists.');
      await txn.delete('item_tag', where: 'item_id = ?', whereArgs: [itemId]);
      for (final name in normalized.values) {
        await txn.insert('tag', {
          'name': name,
        }, conflictAlgorithm: ConflictAlgorithm.ignore);
        final tag = (await txn.query(
          'tag',
          columns: ['id'],
          where: 'name = ?',
          whereArgs: [name],
          limit: 1,
        )).first;
        await txn.insert('item_tag', {
          'item_id': itemId,
          'tag_id': tag['id'],
        }, conflictAlgorithm: ConflictAlgorithm.ignore);
      }
      await txn.delete('tag', where: 'id NOT IN (SELECT tag_id FROM item_tag)');
      await txn.update(
        'learning_plan',
        {'updated_at': DateTime.now().toUtc().toIso8601String()},
        where: 'id = ?',
        whereArgs: [item.first['plan_id']],
      );
    });
    changed();
  }

  Future<List<Map<String, Object?>>> linksForItem(int itemId) => db.query(
    'item_link',
    where: 'item_id = ?',
    whereArgs: [itemId],
    orderBy: 'display_order, id',
  );

  Future<void> addLink(int itemId, String rawUrl, String title) async {
    var url = rawUrl.trim();
    if (url.isEmpty) throw ArgumentError('Enter a link.');
    if (!url.contains('://')) url = 'https://$url';
    final uri = Uri.tryParse(url);
    if (uri == null ||
        !const ['http', 'https'].contains(uri.scheme.toLowerCase()) ||
        uri.host.isEmpty) {
      throw ArgumentError('Only valid HTTP or HTTPS links are supported.');
    }
    if (url.length > 2000) throw ArgumentError('The link is too long.');
    await db.transaction((txn) async {
      final item = await txn.query(
        'learning_item',
        columns: ['plan_id'],
        where: 'id = ?',
        whereArgs: [itemId],
        limit: 1,
      );
      if (item.isEmpty) throw StateError('This item no longer exists.');
      final rows = await txn.rawQuery(
        'SELECT COUNT(*) AS n FROM item_link WHERE item_id = ?',
        [itemId],
      );
      if ((rows.first['n'] as int) >= 50) {
        throw ArgumentError('An item can have at most 50 links.');
      }
      final order = rows.first['n'] as int;
      final now = DateTime.now().toUtc().toIso8601String();
      await txn.insert('item_link', {
        'external_id': _uuid.v4(),
        'item_id': itemId,
        'url': uri.toString(),
        'title': title.trim().isEmpty ? null : title.trim(),
        'display_order': order,
        'created_at': now,
      });
      await txn.update(
        'learning_plan',
        {'updated_at': now},
        where: 'id = ?',
        whereArgs: [item.first['plan_id']],
      );
    });
    changed();
  }

  Future<void> deleteLink(int linkId) async {
    await db.delete('item_link', where: 'id = ?', whereArgs: [linkId]);
    changed();
  }

  Future<int> minutesForItem(int itemId) async {
    final rows = await db.rawQuery(
      'SELECT COALESCE(SUM(minutes), 0) AS total FROM time_log WHERE item_id = ?',
      [itemId],
    );
    return rows.first['total'] as int;
  }

  Future<List<Map<String, Object?>>> timeEntries(int itemId) => db.query(
    'time_log',
    where: 'item_id = ?',
    whereArgs: [itemId],
    orderBy: 'logged_at DESC, id DESC',
  );

  Future<void> logTime(int itemId, int minutes) async {
    if (minutes < 1 || minutes > 1440) {
      throw ArgumentError('Minutes must be between 1 and 1440.');
    }
    final item = await db.query(
      'learning_item',
      columns: ['plan_id'],
      where: 'id = ?',
      whereArgs: [itemId],
      limit: 1,
    );
    if (item.isEmpty) throw StateError('This item no longer exists.');
    final now = DateTime.now().toUtc().toIso8601String();
    await db.transaction((txn) async {
      await txn.insert('time_log', {
        'external_id': _uuid.v4(),
        'item_id': itemId,
        'minutes': minutes,
        'logged_at': now,
      });
      await txn.update(
        'learning_plan',
        {'updated_at': now},
        where: 'id = ?',
        whereArgs: [item.first['plan_id']],
      );
    });
    changed();
  }

  Future<void> deleteTimeEntry(int id) async {
    await db.delete('time_log', where: 'id = ?', whereArgs: [id]);
    changed();
  }

  Future<Map<String, Object?>?> pomodoro() async {
    final value = await meta('pomodoro');
    if (value == null) return null;
    final decoded = jsonDecode(value);
    if (decoded is! Map ||
        decoded['itemId'] is! int ||
        decoded['minutes'] is! int ||
        decoded['endsAt'] is! int ||
        decoded['itemName'] is! String) {
      throw const FormatException('Saved focus timer data is invalid.');
    }
    return Map<String, Object?>.from(decoded);
  }

  Future<void> startPomodoro(
    int itemId,
    String itemName, {
    int minutes = 25,
  }) async {
    if (minutes < 1 || minutes > 180) {
      throw ArgumentError('Focus session must be 1 to 180 minutes.');
    }
    if ((await pomodoro()) != null) {
      throw StateError('A focus timer is already running.');
    }
    final session = <String, Object?>{
      'itemId': itemId,
      'itemName': itemName,
      'minutes': minutes,
      'endsAt': DateTime.now().millisecondsSinceEpoch + minutes * 60000,
    };
    await setMeta('pomodoro', jsonEncode(session));
    changed();
  }

  Future<void> cancelPomodoro() async {
    await db.delete('app_meta', where: 'key = ?', whereArgs: ['pomodoro']);
    changed();
  }

  Future<Map<String, Object?>?> finishPomodoroIfDue({
    int? nowEpochMilliseconds,
  }) async {
    final session = await pomodoro();
    if (session == null ||
        (session['endsAt'] as int) >
            (nowEpochMilliseconds ?? DateTime.now().millisecondsSinceEpoch)) {
      return null;
    }
    await db.transaction((txn) async {
      await txn.delete('app_meta', where: 'key = ?', whereArgs: ['pomodoro']);
      final itemId = session['itemId'] as int;
      final item = await txn.query(
        'learning_item',
        columns: ['plan_id'],
        where: 'id = ?',
        whereArgs: [itemId],
        limit: 1,
      );
      if (item.isEmpty) throw StateError('The focus timer topic was deleted.');
      final now = DateTime.now().toUtc().toIso8601String();
      await txn.insert('time_log', {
        'external_id': _uuid.v4(),
        'item_id': itemId,
        'minutes': session['minutes'],
        'logged_at': now,
      });
      await txn.update(
        'learning_plan',
        {'updated_at': now},
        where: 'id = ?',
        whereArgs: [item.first['plan_id']],
      );
    });
    changed();
    return session;
  }

  Future<int?> confidenceForItem(int itemId) async {
    final rows = await db.query(
      'item_confidence',
      columns: ['level'],
      where: 'item_id = ?',
      whereArgs: [itemId],
      limit: 1,
    );
    return rows.isEmpty ? null : rows.first['level'] as int;
  }

  Future<void> rateConfidence(int itemId, int? level) async {
    if (level != null && (level < 1 || level > 5)) {
      throw ArgumentError('Confidence must be between 1 and 5.');
    }
    await db.transaction((txn) async {
      final rows = await txn.query(
        'learning_item',
        columns: ['plan_id', 'item_type', 'is_completed'],
        where: 'id = ?',
        whereArgs: [itemId],
        limit: 1,
      );
      if (rows.isEmpty) throw StateError('This item no longer exists.');
      if (level == null) {
        await txn.delete(
          'item_confidence',
          where: 'item_id = ?',
          whereArgs: [itemId],
        );
      } else {
        await txn.insert('item_confidence', {
          'item_id': itemId,
          'level': level,
          'rated_at': DateTime.now().toUtc().toIso8601String(),
        }, conflictAlgorithm: ConflictAlgorithm.replace);
        final children = await txn.query(
          'learning_item',
          columns: ['id'],
          where: 'parent_id = ?',
          whereArgs: [itemId],
          limit: 1,
        );
        if (level <= 2 &&
            rows.first['item_type'] == 'TOPIC' &&
            rows.first['is_completed'] == 1 &&
            children.isEmpty) {
          final tomorrow = _day(DateTime.now().add(const Duration(days: 1)));
          final review = await txn.query(
            'item_review',
            columns: ['due_on'],
            where: 'item_id = ?',
            whereArgs: [itemId],
            limit: 1,
          );
          if (review.isEmpty ||
              (review.first['due_on'] as String).compareTo(tomorrow) > 0) {
            await txn.insert('item_review', {
              'item_id': itemId,
              'stage': 0,
              'due_on': tomorrow,
            }, conflictAlgorithm: ConflictAlgorithm.replace);
          }
        }
      }
      await txn.update(
        'learning_plan',
        {'updated_at': DateTime.now().toUtc().toIso8601String()},
        where: 'id = ?',
        whereArgs: [rows.first['plan_id']],
      );
    });
    changed();
  }

  Future<int?> resolveWikiLink(int planId, String target) async {
    final wanted = target.trim().replaceAll(RegExp(r'\s+'), ' ').toLowerCase();
    if (wanted.isEmpty) return null;
    final rows = await db.query(
      'learning_item',
      columns: ['id', 'name'],
      where: 'plan_id = ?',
      whereArgs: [planId],
      orderBy: 'display_order, id',
    );
    for (final row in rows) {
      if ((row['name'] as String)
              .trim()
              .replaceAll(RegExp(r'\s+'), ' ')
              .toLowerCase() ==
          wanted) {
        return row['id'] as int;
      }
    }
    return null;
  }

  Future<List<Map<String, Object?>>> backlinksForItem(int itemId) async {
    final itemRows = await db.query(
      'learning_item',
      columns: ['plan_id', 'name'],
      where: 'id = ?',
      whereArgs: [itemId],
      limit: 1,
    );
    if (itemRows.isEmpty) return [];
    final planId = itemRows.first['plan_id'] as int;
    final target = (itemRows.first['name'] as String)
        .trim()
        .replaceAll(RegExp(r'\s+'), ' ')
        .toLowerCase();
    final notes = await db.rawQuery(
      '''
      SELECT i.id, i.name, n.content FROM item_note n
      JOIN learning_item i ON i.id = n.item_id
      WHERE i.plan_id = ? AND i.id <> ?
      ORDER BY i.display_order, i.id
      ''',
      [planId, itemId],
    );
    final result = <Map<String, Object?>>[];
    final linkPattern = RegExp(
      r'\[\[([^\[\]\n|]{1,200})(?:\|[^\[\]\n]{0,200})?\]\]',
    );
    for (final noteRow in notes) {
      final content = noteRow['content'] as String;
      final matches = linkPattern
          .allMatches(content)
          .any(
            (match) =>
                (match.group(1) ?? '')
                    .trim()
                    .replaceAll(RegExp(r'\s+'), ' ')
                    .toLowerCase() ==
                target,
          );
      if (matches) {
        result.add({'id': noteRow['id'], 'name': noteRow['name']});
      }
    }
    return result;
  }

  Future<Map<String, Object?>?> readingNavigation(int itemId) async {
    final itemRows = await db.query(
      'learning_item',
      columns: ['plan_id'],
      where: 'id = ?',
      whereArgs: [itemId],
      limit: 1,
    );
    if (itemRows.isEmpty) return null;
    final planId = itemRows.first['plan_id'] as int;
    final withNotes = (await db.rawQuery(
      '''
      SELECT i.id FROM item_note n JOIN learning_item i ON i.id = n.item_id
      WHERE i.plan_id = ?
      ''',
      [planId],
    )).map((row) => row['id'] as int).toSet();
    final roots = await tree(planId);
    final ordered = <int>[];
    void visit(List<LearningItem> items) {
      for (final item in items) {
        if (withNotes.contains(item.id)) ordered.add(item.id);
        visit(item.children);
      }
    }

    visit(roots);
    final index = ordered.indexOf(itemId);
    return {
      'previousId': index > 0 ? ordered[index - 1] : null,
      'nextId': index >= 0 && index + 1 < ordered.length
          ? ordered[index + 1]
          : null,
      'index': index + 1,
      'count': ordered.length,
    };
  }

  Future<void> createPlan(
    String name,
    String description, {
    String? targetDate,
  }) async {
    final cleanName = _cleanName(name, 200);
    final cleanDate = _cleanDay(targetDate);
    final now = DateTime.now().toUtc().toIso8601String();
    await db.insert('learning_plan', {
      'external_id': _uuid.v4(),
      'name': cleanName,
      'description': _cleanDescription(description),
      'status': 'ACTIVE',
      'target_date': cleanDate,
      'created_at': now,
      'updated_at': now,
    });
    changed();
  }

  Future<void> updatePlan(
    int id, {
    required String name,
    required String description,
    required String? targetDate,
    required String status,
    required int version,
  }) async {
    final current = await db.query(
      'learning_plan',
      columns: ['version'],
      where: 'id = ?',
      whereArgs: [id],
      limit: 1,
    );
    if (current.isEmpty) throw StateError('This plan no longer exists.');
    if (current.first['version'] != version) {
      throw StateError('This plan changed meanwhile. Reopen it and try again.');
    }
    if (status != 'ACTIVE' && status != 'ARCHIVED') {
      throw ArgumentError('Invalid plan status.');
    }
    await db.update(
      'learning_plan',
      {
        'name': _cleanName(name, 200),
        'description': _cleanDescription(description),
        'target_date': _cleanDay(targetDate),
        'status': status,
        'version': version + 1,
        'updated_at': DateTime.now().toUtc().toIso8601String(),
      },
      where: 'id = ?',
      whereArgs: [id],
    );
    changed();
  }

  Future<void> deletePlan(int id) async {
    await db.delete('learning_plan', where: 'id = ?', whereArgs: [id]);
    changed();
  }

  Future<void> createItem(
    int planId,
    int? parentId,
    String type,
    String name,
    String description, {
    String? priority,
    int? position,
  }) async {
    final cleanName = _cleanName(name, 300);
    _validateItem(type, priority);
    await db.transaction((txn) async {
      if ((await txn.query(
        'learning_plan',
        columns: ['id'],
        where: 'id = ?',
        whereArgs: [planId],
      )).isEmpty) {
        throw StateError('The plan no longer exists.');
      }
      if (parentId != null) await _resolveParent(txn, parentId, planId);
      final siblings = await _siblingIds(txn, planId, parentId);
      final at = position ?? siblings.length;
      if (at < 0 || at > siblings.length) {
        throw RangeError(
          'Position $at is out of range (0..${siblings.length}).',
        );
      }
      final now = DateTime.now().toUtc().toIso8601String();
      final id = await txn.insert('learning_item', {
        'external_id': _uuid.v4(),
        'plan_id': planId,
        'parent_id': parentId,
        'item_type': type,
        'name': cleanName,
        'description': _cleanDescription(description),
        'priority': priority,
        'display_order': at,
        'created_at': now,
        'updated_at': now,
      });
      siblings.insert(at, id);
      await _renumber(txn, siblings);
      await txn.update(
        'learning_plan',
        {'updated_at': now},
        where: 'id = ?',
        whereArgs: [planId],
      );
    });
    changed();
  }

  Future<void> updateItem(
    int id, {
    required String name,
    required String type,
    required String description,
    required String? priority,
    required int version,
  }) async {
    _validateItem(type, priority);
    await db.transaction((txn) async {
      final rows = await txn.query(
        'learning_item',
        columns: ['plan_id', 'version', 'is_completed'],
        where: 'id = ?',
        whereArgs: [id],
        limit: 1,
      );
      if (rows.isEmpty) throw StateError('This item no longer exists.');
      final row = rows.first;
      if (row['version'] != version) {
        throw StateError(
          'This item changed meanwhile. Reopen it and try again.',
        );
      }
      final dropsCompletion = type == 'MODULE' && row['is_completed'] == 1;
      final now = DateTime.now().toUtc().toIso8601String();
      await txn.update(
        'learning_item',
        {
          'name': _cleanName(name, 300),
          'item_type': type,
          'description': _cleanDescription(description),
          'priority': priority,
          'version': version + 1,
          'updated_at': now,
          if (dropsCompletion) 'is_completed': 0,
          if (dropsCompletion) 'completed_at': null,
        },
        where: 'id = ?',
        whereArgs: [id],
      );
      if (dropsCompletion) {
        await txn.delete('item_review', where: 'item_id = ?', whereArgs: [id]);
      }
      await txn.update(
        'learning_plan',
        {'updated_at': now},
        where: 'id = ?',
        whereArgs: [row['plan_id']],
      );
    });
    changed();
  }

  Future<int> descendantCount(int id) async {
    final rows = await db.rawQuery(
      '''
      WITH RECURSIVE descendants(id) AS (
        SELECT id FROM learning_item WHERE parent_id = ?
        UNION ALL SELECT child.id FROM learning_item child
        JOIN descendants d ON child.parent_id = d.id
      ) SELECT COUNT(*) AS n FROM descendants
      ''',
      [id],
    );
    return rows.first['n'] as int;
  }

  Future<void> deleteItem(int id) async {
    await db.transaction((txn) async {
      final rows = await txn.query(
        'learning_item',
        columns: ['plan_id', 'parent_id'],
        where: 'id = ?',
        whereArgs: [id],
        limit: 1,
      );
      if (rows.isEmpty) return;
      final planId = rows.first['plan_id'] as int;
      final parentId = rows.first['parent_id'] as int?;
      await txn.delete('learning_item', where: 'id = ?', whereArgs: [id]);
      await _renumber(txn, await _siblingIds(txn, planId, parentId));
      await txn.update(
        'learning_plan',
        {'updated_at': DateTime.now().toUtc().toIso8601String()},
        where: 'id = ?',
        whereArgs: [planId],
      );
    });
    changed();
  }

  Future<Map<String, int>?> siblingPosition(int id) async {
    final rows = await db.query(
      'learning_item',
      columns: ['plan_id', 'parent_id'],
      where: 'id = ?',
      whereArgs: [id],
      limit: 1,
    );
    if (rows.isEmpty) return null;
    final ids = await _siblingIds(
      db,
      rows.first['plan_id'] as int,
      rows.first['parent_id'] as int?,
    );
    return {'index': ids.indexOf(id), 'count': ids.length};
  }

  Future<void> reorderItem(int id, int position) async {
    await db.transaction((txn) async {
      final rows = await txn.query(
        'learning_item',
        columns: ['plan_id', 'parent_id'],
        where: 'id = ?',
        whereArgs: [id],
        limit: 1,
      );
      if (rows.isEmpty) throw StateError('This item no longer exists.');
      final planId = rows.first['plan_id'] as int;
      final siblings = await _siblingIds(
        txn,
        planId,
        rows.first['parent_id'] as int?,
      );
      siblings.remove(id);
      if (position < 0 || position > siblings.length) {
        throw RangeError('Position $position is out of range.');
      }
      siblings.insert(position, id);
      await _renumber(txn, siblings);
    });
    changed();
  }

  Future<List<Map<String, Object?>>> moveTargets(int id) async {
    final rows = await db.query(
      'learning_item',
      columns: ['plan_id', 'parent_id'],
      where: 'id = ?',
      whereArgs: [id],
      limit: 1,
    );
    if (rows.isEmpty) return [];
    final planId = rows.first['plan_id'] as int;
    final oldParent = rows.first['parent_id'] as int?;
    final all = await db.query(
      'learning_item',
      columns: ['id', 'parent_id', 'name'],
      where: 'plan_id = ?',
      whereArgs: [planId],
      orderBy: 'display_order, id',
    );
    final descendants = await db.rawQuery(
      '''
      WITH RECURSIVE descendants(id) AS (
        SELECT ? UNION ALL SELECT child.id FROM learning_item child
        JOIN descendants d ON child.parent_id = d.id
      ) SELECT id FROM descendants
      ''',
      [id],
    );
    final excluded = descendants.map((row) => row['id'] as int).toSet();
    final output = <Map<String, Object?>>[];
    if (oldParent != null) {
      output.add({'id': null, 'name': 'Top level of the plan', 'depth': 0});
    }
    final children = <int?, List<Map<String, Object?>>>{};
    for (final row in all) {
      children.putIfAbsent(row['parent_id'] as int?, () => []).add(row);
    }
    void visit(int? parentId, int depth) {
      for (final row in children[parentId] ?? const []) {
        final itemId = row['id'] as int;
        if (excluded.contains(itemId)) continue;
        if (itemId != oldParent) {
          output.add({'id': itemId, 'name': row['name'], 'depth': depth});
        }
        visit(itemId, depth + 1);
      }
    }

    visit(null, 0);
    return output;
  }

  Future<void> moveItem(int id, int? newParentId) async {
    await db.transaction((txn) async {
      final rows = await txn.query(
        'learning_item',
        columns: ['plan_id', 'parent_id', 'name', 'version'],
        where: 'id = ?',
        whereArgs: [id],
        limit: 1,
      );
      if (rows.isEmpty) throw StateError('This item no longer exists.');
      final item = rows.first;
      final planId = item['plan_id'] as int;
      final oldParent = item['parent_id'] as int?;
      if (newParentId != null) {
        if (newParentId == id) {
          throw StateError('An item cannot be its own parent.');
        }
        final isDescendant = await txn.rawQuery(
          '''
          WITH RECURSIVE descendants(id) AS (
            SELECT ? UNION ALL SELECT child.id FROM learning_item child
            JOIN descendants d ON child.parent_id = d.id
          ) SELECT id FROM descendants WHERE id = ?
          ''',
          [id, newParentId],
        );
        if (isDescendant.isNotEmpty) {
          throw StateError('An item cannot be moved into its own subtree.');
        }
        await _resolveParent(txn, newParentId, planId);
      }
      final oldSiblings = await _siblingIds(txn, planId, oldParent);
      oldSiblings.remove(id);
      final sameParent = oldParent == newParentId;
      final newSiblings = sameParent
          ? oldSiblings
          : await _siblingIds(txn, planId, newParentId);
      final at = newSiblings.length;
      final now = DateTime.now().toUtc().toIso8601String();
      if (!sameParent) {
        await txn.update(
          'learning_item',
          {
            'parent_id': newParentId,
            'version': (item['version'] as int? ?? 0) + 1,
            'updated_at': now,
          },
          where: 'id = ?',
          whereArgs: [id],
        );
        await _renumber(txn, oldSiblings);
      }
      newSiblings.insert(at, id);
      await _renumber(txn, newSiblings);
    });
    changed();
  }

  Future<void> _resolveParent(
    DatabaseExecutor executor,
    int parentId,
    int planId,
  ) async {
    final rows = await executor.query(
      'learning_item',
      columns: ['plan_id', 'is_completed', 'version'],
      where: 'id = ?',
      whereArgs: [parentId],
      limit: 1,
    );
    if (rows.isEmpty) throw StateError('The parent item no longer exists.');
    final parent = rows.first;
    if (parent['plan_id'] != planId) {
      throw StateError('The parent item belongs to a different plan.');
    }
    if (parent['is_completed'] == 1) {
      await executor.update(
        'learning_item',
        {
          'is_completed': 0,
          'completed_at': null,
          'version': (parent['version'] as int? ?? 0) + 1,
          'updated_at': DateTime.now().toUtc().toIso8601String(),
        },
        where: 'id = ?',
        whereArgs: [parentId],
      );
      await executor.delete(
        'item_review',
        where: 'item_id = ?',
        whereArgs: [parentId],
      );
    }
  }

  Future<List<int>> _siblingIds(
    DatabaseExecutor executor,
    int planId,
    int? parentId,
  ) async {
    final rows = await executor.query(
      'learning_item',
      columns: ['id'],
      where: 'plan_id = ? AND parent_id IS ?',
      whereArgs: [planId, parentId],
      orderBy: 'display_order, id',
    );
    return rows.map((row) => row['id'] as int).toList();
  }

  Future<void> _renumber(DatabaseExecutor executor, List<int> ids) async {
    final now = DateTime.now().toUtc().toIso8601String();
    for (var index = 0; index < ids.length; index++) {
      await executor.rawUpdate(
        '''
        UPDATE learning_item
        SET display_order = ?, version = version + 1, updated_at = ?
        WHERE id = ? AND display_order <> ?
        ''',
        [index, now, ids[index], index],
      );
    }
  }

  String _cleanName(String value, int limit) {
    final name = value.trim();
    if (name.isEmpty) throw ArgumentError('Enter a name.');
    if (name.length > limit) {
      throw ArgumentError('The name is longer than $limit characters.');
    }
    return name;
  }

  String? _cleanDescription(String value) {
    final text = value.trim();
    if (text.length > 4000) {
      throw ArgumentError('The description is longer than 4000 characters.');
    }
    return text.isEmpty ? null : text;
  }

  String? _cleanDay(String? value) {
    final day = value?.trim() ?? '';
    if (day.isEmpty) return null;
    if (!RegExp(r'^\d{4}-\d{2}-\d{2}$').hasMatch(day) ||
        DateTime.tryParse(day) == null) {
      throw ArgumentError('Enter the date as YYYY-MM-DD.');
    }
    return day;
  }

  void _validateItem(String type, String? priority) {
    if (type != 'MODULE' && type != 'TOPIC') {
      throw ArgumentError('Choose a valid item type.');
    }
    if (priority != null &&
        !const ['MUST', 'SHOULD', 'NICE'].contains(priority)) {
      throw ArgumentError('Choose a valid priority.');
    }
  }

  Future<void> setPlanStatus(int id, String status) async {
    if (status != 'ACTIVE' && status != 'ARCHIVED') {
      throw ArgumentError('Invalid plan status.');
    }
    await db.rawUpdate(
      'UPDATE learning_plan SET status = ?, version = version + 1, updated_at = ? WHERE id = ?',
      [status, DateTime.now().toUtc().toIso8601String(), id],
    );
    changed();
  }

  Future<void> importPlanJson(String source) async {
    final decoded = jsonDecode(source);
    if (decoded is! Map<String, dynamic> ||
        decoded['format'] != 'learning-tracker-plan' ||
        decoded['version'] != 1 ||
        decoded['plan'] is! Map ||
        decoded['items'] is! List) {
      throw const FormatException(
        'Unsupported file. Choose a Learning Tracker plan JSON export (version 1).',
      );
    }
    final planData = Map<String, dynamic>.from(decoded['plan'] as Map);
    final name = (planData['name'] as String? ?? '').trim();
    if (name.isEmpty) throw const FormatException('The plan has no name.');
    final existing = await db.query(
      'learning_plan',
      columns: ['id'],
      where: 'name = ?',
      whereArgs: [name],
      limit: 1,
    );
    if (existing.isNotEmpty) {
      throw FormatException(
        'A plan named "$name" already exists. Rename or archive it before importing.',
      );
    }
    final now = DateTime.now().toUtc().toIso8601String();
    await db.transaction((txn) async {
      final planId = await txn.insert('learning_plan', {
        'external_id': (planData['id'] as String?) ?? _uuid.v4(),
        'name': name,
        'description': planData['description'],
        'status': planData['status'] == 'ARCHIVED' ? 'ARCHIVED' : 'ACTIVE',
        'target_date': planData['targetDate'],
        'created_at': planData['createdAt'] ?? now,
        'updated_at': planData['updatedAt'] ?? now,
      });
      final roots = decoded['items'] as List;
      for (var i = 0; i < roots.length; i++) {
        final root = roots[i];
        if (root is! Map) throw FormatException('Item ${i + 1} is not valid.');
        await _importItem(
          txn,
          planId,
          null,
          Map<String, dynamic>.from(root),
          i,
          now,
        );
      }
    });
    changed();
  }

  Future<void> _importItem(
    Transaction txn,
    int planId,
    int? parentId,
    Map<String, dynamic> data,
    int order,
    String now,
  ) async {
    final name = (data['name'] as String? ?? '').trim();
    final type = data['type'] == 'MODULE'
        ? 'MODULE'
        : data['type'] == 'TOPIC'
        ? 'TOPIC'
        : null;
    if (name.isEmpty || type == null) {
      throw const FormatException('Each item needs a name and a valid type.');
    }
    final itemId = await txn.insert('learning_item', {
      'external_id': (data['id'] as String?) ?? _uuid.v4(),
      'plan_id': planId,
      'parent_id': parentId,
      'item_type': type,
      'name': name,
      'description': data['description'],
      'priority': data['priority'],
      'is_completed': data['completed'] == true ? 1 : 0,
      'completed_at': data['completedAt'],
      'display_order': data['displayOrder'] is int
          ? data['displayOrder']
          : order,
      'created_at': data['createdAt'] ?? now,
      'updated_at': data['updatedAt'] ?? now,
    });
    final note = data['note'];
    if (note is Map && note['content'] is String) {
      final format = note['format'] == 'HTML' ? 'HTML' : 'MARKDOWN';
      final noteDate = note['updatedAt'] as String? ?? now;
      await txn.insert('item_note', {
        'item_id': itemId,
        'content': note['content'],
        'format': format,
        'updated_at': noteDate,
      });
      await syncFlashcardsFromNote(
        txn,
        itemId,
        note['content'] as String,
        format,
        noteDate,
      );
    }
    final review = data['review'];
    if (review is Map && review['dueOn'] is String) {
      await txn.insert('item_review', {
        'item_id': itemId,
        'stage': review['stage'] is int ? review['stage'] : 0,
        'due_on': review['dueOn'],
      });
    }
    final children = data['children'];
    if (children is List) {
      for (var i = 0; i < children.length; i++) {
        final child = children[i];
        if (child is! Map) {
          throw FormatException('Child item of "$name" is not valid.');
        }
        await _importItem(
          txn,
          planId,
          itemId,
          Map<String, dynamic>.from(child),
          i,
          now,
        );
      }
    }
  }

  Future<Map<String, Object?>> exportPlan(int id) async {
    final rows = await db.query(
      'learning_plan',
      where: 'id = ?',
      whereArgs: [id],
      limit: 1,
    );
    if (rows.isEmpty) throw StateError('Plan no longer exists.');
    final plan = rows.first;
    final tree = await treeForExport(id);
    return {
      'format': 'learning-tracker-plan',
      'version': 1,
      'exportedAt': DateTime.now().toUtc().toIso8601String(),
      'plan': {
        'id': plan['external_id'],
        'name': plan['name'],
        'description': plan['description'],
        'status': plan['status'],
        'targetDate': plan['target_date'],
        'createdAt': plan['created_at'],
        'updatedAt': plan['updated_at'],
      },
      'items': tree,
    };
  }

  Future<void> backupTo(String filePath) async {
    if (filePath.trim().isEmpty) {
      throw ArgumentError('Choose a destination for the database backup.');
    }
    final escapedPath = filePath.replaceAll("'", "''");
    await db.execute("VACUUM INTO '$escapedPath'");
  }

  Future<List<Map<String, Object?>>> treeForExport(int planId) async {
    final rows = await db.query(
      'learning_item',
      where: 'plan_id = ?',
      whereArgs: [planId],
      orderBy: 'display_order, id',
    );
    final byParent = <int?, List<Map<String, Object?>>>{};
    for (final row in rows) {
      byParent.putIfAbsent(row['parent_id'] as int?, () => []).add(row);
    }
    Future<List<Map<String, Object?>>> build(int? parentId) async {
      final output = <Map<String, Object?>>[];
      for (final row in byParent[parentId] ?? []) {
        final id = row['id'] as int;
        final result = <String, Object?>{
          'id': row['external_id'],
          'type': row['item_type'],
          'name': row['name'],
          'description': row['description'],
          'priority': row['priority'],
          'completed': (row['is_completed'] as int) == 1,
          'completedAt': row['completed_at'],
          'displayOrder': row['display_order'],
          'version': row['version'],
          'createdAt': row['created_at'],
          'updatedAt': row['updated_at'],
        };
        final itemNote = await note(id);
        if (itemNote != null) {
          result['note'] = {
            'format': itemNote['format'],
            'content': itemNote['content'],
            'updatedAt': itemNote['updated_at'],
          };
        }
        final review = await db.query(
          'item_review',
          where: 'item_id = ?',
          whereArgs: [id],
          limit: 1,
        );
        if (review.isNotEmpty) {
          result['review'] = {
            'stage': review.first['stage'],
            'dueOn': review.first['due_on'],
          };
        }
        final nested = await build(id);
        if (nested.isNotEmpty) result['children'] = nested;
        output.add(result);
      }
      return output;
    }

    return build(null);
  }

  static String _day(DateTime date) =>
      '${date.year.toString().padLeft(4, '0')}-${date.month.toString().padLeft(2, '0')}-${date.day.toString().padLeft(2, '0')}';
}
