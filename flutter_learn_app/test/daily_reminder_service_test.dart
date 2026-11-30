import 'dart:math';

import 'package:flutter_test/flutter_test.dart';
import 'package:learning_tracker_flutter/data/daily_reminder_service.dart';

void main() {
  test(
    'reminder picks only eligible topics and avoids repeats before cycling',
    () {
      final topics = ['unread A', 'unread B', 'unread C'];

      final selected = shuffledReminderTopics(topics, 7, random: Random(4));

      expect(selected, hasLength(7));
      expect(selected.toSet(), topics.toSet());
      expect(selected.take(3).toSet(), topics.toSet());
      expect(selected.skip(3).take(3).toSet(), topics.toSet());
    },
  );

  test('no reminders are selected when Short Read has no unread topics', () {
    expect(shuffledReminderTopics<String>([], 30), isEmpty);
  });

  test('reminder candidates match the Short Read time limit', () {
    final eligible = {
      'id': 1,
      'name': 'Brief note',
      'plan_name': 'Plan',
      'parent_name': null,
      'format': 'MARKDOWN',
      'content': 'One small note.',
    };
    final tooLong = {
      'id': 2,
      'name': 'Long note',
      'plan_name': 'Plan',
      'parent_name': null,
      'format': 'MARKDOWN',
      'content': List.filled(3000, 'word').join(' '),
    };

    expect(eligibleReminderTopics([eligible, tooLong]), [eligible]);
  });
}
