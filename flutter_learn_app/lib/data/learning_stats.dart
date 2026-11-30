import 'package:sqflite/sqflite.dart';

class LearningTotals {
  const LearningTotals({
    required this.topicsDone,
    required this.notes,
    required this.reviewStages,
    required this.cardStages,
    required this.plansFinished,
    required this.currentStreak,
    required this.bestStreak,
  });

  final int topicsDone;
  final int notes;
  final int reviewStages;
  final int cardStages;
  final int plansFinished;
  final int currentStreak;
  final int bestStreak;

  int get xp =>
      topicsDone * 20 + notes * 15 + reviewStages * 10 + cardStages * 5;
}

class LearningLevel {
  const LearningLevel({
    required this.level,
    required this.into,
    required this.span,
    required this.nextAt,
    required this.title,
  });

  final int level;
  final int into;
  final int span;
  final int nextAt;
  final String title;

  factory LearningLevel.fromXp(int xp) {
    final safeXp = xp < 0 ? 0 : xp;
    final level = ((1 + _sqrt(1 + 8 * safeXp / 100)) / 2).floor().clamp(
      1,
      1000000,
    );
    final start = 50 * level * (level - 1);
    final next = 50 * (level + 1) * level;
    const titles = [
      'Curious',
      'Learner',
      'Explorer',
      'Practitioner',
      'Scholar',
      'Expert',
      'Master',
      'Sage',
      'Luminary',
    ];
    return LearningLevel(
      level: level,
      into: safeXp - start,
      span: next - start,
      nextAt: next,
      title: titles[((level - 1) ~/ 3).clamp(0, titles.length - 1)],
    );
  }
}

class LearningBadge {
  const LearningBadge({
    required this.id,
    required this.title,
    required this.description,
    required this.icon,
    required this.value,
    required this.target,
  });

  final String id;
  final String title;
  final String description;
  final String icon;
  final int value;
  final int target;

  bool get earned => value >= target;
  double get progress => target == 0 ? 1 : (value / target).clamp(0, 1);
}

class DayActivity {
  const DayActivity({required this.day, required this.actions});
  final String day;
  final int actions;
}

class LearningStats {
  const LearningStats({
    required this.totals,
    required this.level,
    required this.badges,
    required this.goal,
    required this.actionsToday,
    required this.week,
    required this.topicsWeek,
  });

  final LearningTotals totals;
  final LearningLevel level;
  final List<LearningBadge> badges;
  final int goal;
  final int actionsToday;
  final List<DayActivity> week;
  final List<DayActivity> topicsWeek;
}

Future<LearningStats> loadLearningStats(
  Database database, {
  int goal = 10,
  DateTime? now,
}) async {
  final date = now ?? DateTime.now();
  final today = _day(date);
  final weekStart = _day(date.subtract(const Duration(days: 6)));
  final completed = await database.rawQuery('''
    SELECT created_at, completed_at FROM learning_item i
    WHERE is_completed = 1 AND completed_at IS NOT NULL AND item_type = 'TOPIC'
      AND NOT EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id)
  ''');
  final topicDays = <String, int>{};
  final actionDays = <String, int>{};
  final mine = <Map<String, Object?>>[];
  for (final row in completed) {
    final created = DateTime.parse(row['created_at'] as String);
    final completedAt = DateTime.parse(row['completed_at'] as String);
    if (completedAt.difference(created).inMilliseconds.abs() <= 5000) continue;
    mine.add(row);
    final day = _day(completedAt);
    topicDays.update(day, (n) => n + 1, ifAbsent: () => 1);
    actionDays.update(day, (n) => n + 1, ifAbsent: () => 1);
  }

  final reviews = await database.rawQuery('''
    SELECT last_reviewed_at AS at FROM flashcard WHERE last_reviewed_at IS NOT NULL
    UNION ALL
    SELECT last_reviewed_at AS at FROM item_review WHERE last_reviewed_at IS NOT NULL
  ''');
  for (final row in reviews) {
    final timestamp = row['at'] as String;
    final day = _day(DateTime.parse(timestamp));
    actionDays.update(day, (n) => n + 1, ifAbsent: () => 1);
  }

  final noteRows = await database.rawQuery('''
    SELECT COUNT(*) AS n FROM item_note n JOIN learning_item i ON i.id = n.item_id
    WHERE (julianday(n.updated_at) - julianday(i.created_at)) * 86400 > 60
  ''');
  final cardRows = await database.rawQuery(
    'SELECT COALESCE(SUM(stage), 0) AS n FROM flashcard',
  );
  final reviewRows = await database.rawQuery(
    '''
    SELECT COALESCE((SELECT SUM(stage) FROM item_review), 0)
      + 3 * (SELECT COUNT(*) FROM learning_item i
        WHERE i.is_completed = 1 AND i.item_type = 'TOPIC'
          AND NOT EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id)
          AND abs(julianday(i.completed_at) - julianday(i.created_at)) * 86400 > 5
          AND NOT EXISTS (SELECT 1 FROM item_review r WHERE r.item_id = i.id)
          AND i.completed_at < ?) AS n
    ''',
    [date.subtract(const Duration(days: 37)).toUtc().toIso8601String()],
  );
  final finishedRows = await database.rawQuery('''
    SELECT COUNT(*) AS n FROM (
      SELECT i.plan_id FROM learning_item i
      WHERE i.item_type = 'TOPIC'
        AND NOT EXISTS (SELECT 1 FROM learning_item c WHERE c.parent_id = i.id)
      GROUP BY i.plan_id HAVING COUNT(*) > 0 AND SUM(i.is_completed) = COUNT(*)
    )
  ''');

  final activeDays = actionDays.keys.toSet();
  final sortedDays = activeDays.toList()..sort();
  var best = 0;
  var run = 0;
  String? previous;
  for (final day in sortedDays) {
    run = previous != null && _addDays(previous, 1) == day ? run + 1 : 1;
    if (run > best) best = run;
    previous = day;
  }
  var current = 0;
  var cursor = activeDays.contains(today) ? today : _addDays(today, -1);
  while (activeDays.contains(cursor)) {
    current++;
    cursor = _addDays(cursor, -1);
  }

  final week = <DayActivity>[];
  final topicsWeek = <DayActivity>[];
  for (var index = 0; index < 7; index++) {
    final day = _addDays(weekStart, index);
    week.add(DayActivity(day: day, actions: actionDays[day] ?? 0));
    topicsWeek.add(DayActivity(day: day, actions: topicDays[day] ?? 0));
  }

  final totals = LearningTotals(
    topicsDone: mine.length,
    notes: noteRows.first['n'] as int,
    reviewStages: reviewRows.first['n'] as int,
    cardStages: cardRows.first['n'] as int,
    plansFinished: finishedRows.first['n'] as int,
    currentStreak: current,
    bestStreak: best,
  );
  return LearningStats(
    totals: totals,
    level: LearningLevel.fromXp(totals.xp),
    badges: _badges(totals),
    goal: goal,
    actionsToday: actionDays[today] ?? 0,
    week: week,
    topicsWeek: topicsWeek,
  );
}

List<LearningBadge> _badges(LearningTotals totals) => [
  _badge(
    'first-step',
    'First step',
    'Complete your first topic',
    'footsteps',
    totals.topicsDone,
    1,
  ),
  _badge(
    'topics-10',
    'Getting going',
    'Complete 10 topics',
    'done_all',
    totals.topicsDone,
    10,
  ),
  _badge(
    'topics-50',
    'On a roll',
    'Complete 50 topics',
    'rocket_launch',
    totals.topicsDone,
    50,
  ),
  _badge(
    'topics-100',
    'Centurion',
    'Complete 100 topics',
    'military_tech',
    totals.topicsDone,
    100,
  ),
  _badge(
    'topics-500',
    'Unstoppable',
    'Complete 500 topics',
    'emoji_events',
    totals.topicsDone,
    500,
  ),
  _badge(
    'streak-3',
    'Warming up',
    'A 3-day streak',
    'local_fire_department',
    totals.bestStreak,
    3,
  ),
  _badge(
    'streak-7',
    'One week strong',
    'A 7-day streak',
    'whatshot',
    totals.bestStreak,
    7,
  ),
  _badge(
    'streak-30',
    'Habit formed',
    'A 30-day streak',
    'flare',
    totals.bestStreak,
    30,
  ),
  _badge(
    'notes-10',
    'Note taker',
    'Write 10 notes',
    'edit_note',
    totals.notes,
    10,
  ),
  _badge(
    'notes-100',
    'Author',
    'Write 100 notes',
    'library_books',
    totals.notes,
    100,
  ),
  _badge(
    'cards-100',
    'Card shark',
    'Move flashcards up 100 stages',
    'style',
    totals.cardStages,
    100,
  ),
  _badge(
    'reviews-50',
    'Memory keeper',
    'Pass 50 topic reviews',
    'autorenew',
    totals.reviewStages,
    50,
  ),
  _badge(
    'plan-done',
    'Finisher',
    'Finish a whole plan',
    'workspace_premium',
    totals.plansFinished,
    1,
  ),
];

LearningBadge _badge(
  String id,
  String title,
  String description,
  String icon,
  int value,
  int target,
) => LearningBadge(
  id: id,
  title: title,
  description: description,
  icon: icon,
  value: value,
  target: target,
);

String encouragement(int actions, int goal, int streak) {
  if (actions >= goal) {
    return streak > 1
        ? 'Goal reached! $streak days in a row. Keep the streak alive tomorrow.'
        : 'Goal reached! Great work today.';
  }
  if (actions > 0) {
    return 'Nice progress. ${goal - actions} more to reach today’s goal.';
  }
  if (streak > 0) return 'Keep your streak: you’re on a $streak-day run.';
  return 'Ready to learn? Start with a few flashcards or the next topic in a plan.';
}

String _day(DateTime value) {
  final date = value.toLocal();
  return '${date.year.toString().padLeft(4, '0')}-${date.month.toString().padLeft(2, '0')}-${date.day.toString().padLeft(2, '0')}';
}

String _addDays(String day, int amount) {
  final parts = day.split('-').map(int.parse).toList();
  return _day(DateTime(parts[0], parts[1], parts[2] + amount));
}

double _sqrt(double value) {
  if (value <= 0) return 0;
  var x = value;
  var next = (x + value / x) / 2;
  while ((next - x).abs() > 0.000001) {
    x = next;
    next = (x + value / x) / 2;
  }
  return next;
}
