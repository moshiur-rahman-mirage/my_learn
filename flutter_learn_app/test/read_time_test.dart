import 'dart:math';

import 'package:flutter_test/flutter_test.dart';
import 'package:learning_tracker_flutter/data/read_time.dart';

void main() {
  test('estimates reading time from readable note text', () {
    final candidate = ShortReadCandidate.fromRow({
      'id': 7,
      'name': 'Present value',
      'plan_name': 'Finance',
      'parent_name': null,
      'format': 'MARKDOWN',
      'content': '# Net present value\n\nDiscount future cash flows to today.',
    });

    expect(candidate.wordCount, 9);
    expect(candidate.minutes, 1);
  });

  test('keeps recommendations within budget and varies the first note', () {
    final candidates = [_candidate(1, 4), _candidate(2, 3), _candidate(3, 2)];

    final result = recommendRandomShortReads(
      candidates,
      5,
      previousFirstId: 1,
      random: Random(4),
    );

    expect(result, isNotEmpty);
    expect(result.first.itemId, isNot(1));
    expect(
      result.fold<int>(0, (total, item) => total + item.minutes),
      lessThanOrEqualTo(5),
    );
  });

  test('does not recommend a note longer than the available time', () {
    expect(recommendRandomShortReads([_candidate(1, 6)], 5), isEmpty);
  });
}

ShortReadCandidate _candidate(int id, int minutes) => ShortReadCandidate(
  itemId: id,
  name: 'Note $id',
  planName: 'Plan',
  parentName: null,
  minutes: minutes,
  wordCount: minutes * 180,
);
