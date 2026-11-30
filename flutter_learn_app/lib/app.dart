import 'dart:convert';
import 'dart:io';
import 'dart:async';
import 'dart:math' as math;

import 'package:file_picker/file_picker.dart';
import 'package:flutter_markdown_plus/flutter_markdown_plus.dart';
import 'package:html/parser.dart' as html_parser;
import 'package:material_ui/material_ui.dart';
import 'package:mobile_scanner/mobile_scanner.dart';
import 'package:path_provider/path_provider.dart';
import 'package:share_plus/share_plus.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:url_launcher/url_launcher.dart';

import 'data/app_database.dart';
import 'data/daily_reminder_service.dart';
import 'data/learning_stats.dart';
import 'data/models.dart';
import 'data/read_time.dart';
import 'data/sync_service.dart';
import 'ui/item_tools.dart';

final GlobalKey<NavigatorState> learningTrackerNavigatorKey =
    GlobalKey<NavigatorState>();

class LearningTrackerApp extends StatefulWidget {
  const LearningTrackerApp({required this.database, super.key});

  final AppDatabase database;

  @override
  State<LearningTrackerApp> createState() => _LearningTrackerAppState();
}

class _LearningTrackerAppState extends State<LearningTrackerApp> {
  final ValueNotifier<ThemeMode> _themeMode = ValueNotifier(ThemeMode.system);
  final ValueNotifier<String> _accentName = ValueNotifier('green');
  static const _accents = <String, Color>{
    'teal': Color(0xff087f8c),
    'blue': Color(0xff2563eb),
    'green': Color(0xff167c69),
    'amber': Color(0xffb7791f),
    'violet': Color(0xff7c3aed),
  };

  @override
  void initState() {
    super.initState();
    SharedPreferences.getInstance().then((prefs) {
      final name = prefs.getString('theme_mode') ?? 'system';
      _themeMode.value = ThemeMode.values.firstWhere(
        (mode) => mode.name == name,
        orElse: () => ThemeMode.system,
      );
      final accent = prefs.getString('accent_name') ?? 'green';
      _accentName.value = _accents.containsKey(accent) ? accent : 'green';
    });
  }

  @override
  void dispose() {
    DailyReminderService.instance.dispose();
    _themeMode.dispose();
    _accentName.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => ValueListenableBuilder<ThemeMode>(
    valueListenable: _themeMode,
    builder: (context, mode, _) => ValueListenableBuilder<String>(
      valueListenable: _accentName,
      builder: (context, accent, _) {
        final seed = _accents[accent] ?? _accents['green']!;
        return MaterialApp(
          navigatorKey: learningTrackerNavigatorKey,
          title: 'Learning Tracker',
          themeMode: mode,
          theme: _buildAppTheme(seed, Brightness.light),
          darkTheme: _buildAppTheme(seed, Brightness.dark),
          home: AppShell(
            database: widget.database,
            themeMode: _themeMode,
            accentName: _accentName,
          ),
        );
      },
    ),
  );
}

ThemeData _buildAppTheme(Color seed, Brightness brightness) {
  final dark = brightness == Brightness.dark;
  final scheme = ColorScheme.fromSeed(seedColor: seed, brightness: brightness);
  final background = dark ? const Color(0xff101614) : const Color(0xfff4f7f6);
  final surface = dark ? const Color(0xff18211e) : Colors.white;
  final outline = dark ? const Color(0xff2a3934) : const Color(0xffe3eae7);
  final roundedCard = RoundedRectangleBorder(
    borderRadius: BorderRadius.circular(20),
    side: BorderSide(color: outline),
  );
  return ThemeData(
    colorScheme: scheme,
    scaffoldBackgroundColor: background,
    useMaterial3: true,
    visualDensity: VisualDensity.standard,
    appBarTheme: AppBarTheme(
      centerTitle: false,
      backgroundColor: background,
      surfaceTintColor: Colors.transparent,
      titleTextStyle: TextStyle(
        color: scheme.onSurface,
        fontSize: 21,
        fontWeight: FontWeight.w700,
      ),
    ),
    cardTheme: CardThemeData(
      color: surface,
      elevation: 0,
      margin: const EdgeInsets.symmetric(vertical: 6),
      shape: roundedCard,
    ),
    navigationBarTheme: NavigationBarThemeData(
      height: 76,
      backgroundColor: surface,
      indicatorColor: scheme.primary.withAlpha(dark ? 58 : 28),
      labelTextStyle: WidgetStateProperty.resolveWith(
        (states) => TextStyle(
          fontSize: 12,
          fontWeight: states.contains(WidgetState.selected)
              ? FontWeight.w700
              : FontWeight.w500,
        ),
      ),
    ),
    inputDecorationTheme: InputDecorationTheme(
      filled: true,
      fillColor: surface,
      contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
      border: OutlineInputBorder(
        borderRadius: BorderRadius.circular(14),
        borderSide: BorderSide(color: outline),
      ),
      enabledBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(14),
        borderSide: BorderSide(color: outline),
      ),
      focusedBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(14),
        borderSide: BorderSide(color: scheme.primary, width: 1.5),
      ),
    ),
    snackBarTheme: SnackBarThemeData(
      behavior: SnackBarBehavior.floating,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
    ),
  );
}

class _PlanCover extends StatelessWidget {
  const _PlanCover({required this.name, this.width = 64, this.height = 82});

  final String name;
  final double width;
  final double height;

  @override
  Widget build(BuildContext context) {
    const palettes = [
      (Color(0xff3f7f78), Color(0xff2c5c57)),
      (Color(0xff4f6d9a), Color(0xff384f73)),
      (Color(0xffb0694a), Color(0xff8a4f36)),
      (Color(0xff7a5a83), Color(0xff5b4262)),
      (Color(0xff3d7a96), Color(0xff2b5a6f)),
      (Color(0xff4f8a66), Color(0xff3a684c)),
    ];
    final hash = name.codeUnits.fold<int>(
      17,
      (value, unit) => (value * 31 + unit) & 0x7fffffff,
    );
    final colors = palettes[hash % palettes.length];
    final lower = name.toLowerCase();
    final icon =
        lower.contains('finance') ||
            lower.contains('mba') ||
            lower.contains('business') ||
            lower.contains('odoo')
        ? Icons.business_center_outlined
        : lower.contains('java') || lower.contains('spring')
        ? Icons.coffee_outlined
        : lower.contains('data') ||
              lower.contains('algorithm') ||
              lower.contains('dsa')
        ? Icons.account_tree_outlined
        : lower.contains('cloud') || lower.contains('aws')
        ? Icons.cloud_outlined
        : lower.contains('manager') || lower.contains('leadership')
        ? Icons.groups_2_outlined
        : Icons.menu_book_outlined;
    final words = name
        .replaceAll(RegExp(r'[-_]'), ' ')
        .split(RegExp(r'\s+'))
        .where((word) => word.isNotEmpty)
        .toList();
    final firstWord = words.firstOrNull ?? '?';
    final initials = words.length > 1
        ? '${words[0][0]}${words[1][0]}'.toUpperCase()
        : firstWord.substring(0, firstWord.length > 1 ? 2 : 1).toUpperCase();
    return Container(
      width: width,
      height: height,
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [colors.$1, colors.$2],
        ),
        borderRadius: BorderRadius.circular(15),
        boxShadow: [
          BoxShadow(
            color: colors.$2.withAlpha(55),
            blurRadius: 12,
            offset: const Offset(0, 5),
          ),
        ],
      ),
      child: Stack(
        children: [
          Positioned(
            left: 8,
            top: 0,
            bottom: 0,
            child: Container(width: 1, color: Colors.white.withAlpha(70)),
          ),
          Center(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Icon(icon, size: width * .35, color: Colors.white),
                const SizedBox(height: 5),
                Text(
                  initials,
                  style: TextStyle(
                    color: Colors.white.withAlpha(225),
                    fontSize: width * .17,
                    fontWeight: FontWeight.w900,
                    letterSpacing: 1.4,
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class AppShell extends StatefulWidget {
  const AppShell({
    required this.database,
    required this.themeMode,
    required this.accentName,
    super.key,
  });

  final AppDatabase database;
  final ValueNotifier<ThemeMode> themeMode;
  final ValueNotifier<String> accentName;

  @override
  State<AppShell> createState() => _AppShellState();
}

class _AppShellState extends State<AppShell> {
  int _index = 0;

  @override
  Widget build(BuildContext context) {
    final pages = [
      HomePage(
        database: widget.database,
        onOpenPlans: () => setState(() => _index = 1),
        onOpenShortReads: () => setState(() => _index = 2),
      ),
      PlansPage(database: widget.database),
      ShortReadPage(database: widget.database),
      SearchPage(database: widget.database),
      FlashcardsPage(database: widget.database),
      ProfilePage(
        database: widget.database,
        themeMode: widget.themeMode,
        accentName: widget.accentName,
      ),
    ];
    return Scaffold(
      body: SafeArea(
        top: false,
        child: IndexedStack(index: _index, children: pages),
      ),
      bottomNavigationBar: NavigationBar(
        selectedIndex: _index,
        onDestinationSelected: (index) => setState(() => _index = index),
        destinations: const [
          NavigationDestination(
            icon: Icon(Icons.home_outlined),
            selectedIcon: Icon(Icons.home),
            label: 'Home',
          ),
          NavigationDestination(
            icon: Icon(Icons.account_tree_outlined),
            selectedIcon: Icon(Icons.account_tree),
            label: 'Plans',
          ),
          NavigationDestination(
            icon: Icon(Icons.menu_book_outlined),
            selectedIcon: Icon(Icons.menu_book),
            label: 'Short Read',
          ),
          NavigationDestination(icon: Icon(Icons.search), label: 'Search'),
          NavigationDestination(
            icon: Icon(Icons.style_outlined),
            selectedIcon: Icon(Icons.style),
            label: 'Cards',
          ),
          NavigationDestination(
            icon: Icon(Icons.person_outline),
            selectedIcon: Icon(Icons.person),
            label: 'Profile',
          ),
        ],
      ),
    );
  }
}

class _AsyncView<T> extends StatefulWidget {
  const _AsyncView({
    required this.database,
    required this.load,
    required this.builder,
    this.loadKey,
  });

  final AppDatabase database;
  final Future<T> Function() load;
  final Widget Function(BuildContext, T) builder;
  final Object? loadKey;

  @override
  State<_AsyncView<T>> createState() => _AsyncViewState<T>();
}

class _AsyncViewState<T> extends State<_AsyncView<T>> {
  late Future<T> _future;
  T? _previousData;
  bool _hasPreviousData = false;

  @override
  void initState() {
    super.initState();
    widget.database.revision.addListener(_reload);
    _future = widget.load();
  }

  @override
  void didUpdateWidget(covariant _AsyncView<T> oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.database != widget.database) {
      oldWidget.database.revision.removeListener(_reload);
      widget.database.revision.addListener(_reload);
      _future = widget.load();
    } else if (oldWidget.loadKey != widget.loadKey) {
      _future = widget.load();
    }
  }

  void _reload() {
    setState(() => _future = widget.load());
  }

  @override
  void dispose() {
    widget.database.revision.removeListener(_reload);
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => FutureBuilder<T>(
    future: _future,
    builder: (context, snapshot) {
      if (snapshot.hasError) {
        return _ErrorPanel(error: snapshot.error);
      }
      if (snapshot.hasData) {
        _previousData = snapshot.data;
        _hasPreviousData = true;
        return widget.builder(context, snapshot.data as T);
      }
      if (_hasPreviousData) {
        return widget.builder(context, _previousData as T);
      }
      return const Center(child: CircularProgressIndicator());
    },
  );
}

class _ErrorPanel extends StatelessWidget {
  const _ErrorPanel({required this.error});
  final Object? error;

  @override
  Widget build(BuildContext context) => Center(
    child: Padding(
      padding: const EdgeInsets.all(24),
      child: Text('Something went wrong: $error', textAlign: TextAlign.center),
    ),
  );
}

void _showError(BuildContext context, Object error) {
  ScaffoldMessenger.of(context)
      .showSnackBar(SnackBar(content: Text(error.toString())));
}

class HomePage extends StatelessWidget {
  const HomePage({
    required this.database,
    required this.onOpenPlans,
    required this.onOpenShortReads,
    super.key,
  });
  final AppDatabase database;
  final VoidCallback onOpenPlans;
  final VoidCallback onOpenShortReads;

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Today')),
    body: _AsyncView<List<Object>>(
      database: database,
      load: () async => [
        await database.plans(includeArchived: false),
        await database.unreadNotes(),
        await database.dueCards(),
        await database.dueReviews(),
        await database.db.rawQuery(
          "SELECT COALESCE(SUM(minutes), 0) AS n FROM time_log WHERE substr(logged_at, 1, 10) = ?",
          [_today()],
        ),
        await loadLearningStats(
          database.db,
          goal:
              int.tryParse(await database.meta('pref_daily_goal') ?? '') ?? 10,
        ),
      ],
      builder: (context, values) {
        final plans = values[0] as List<LearningPlan>;
        final unread = values[1] as List<Map<String, Object?>>;
        final cards = values[2] as List<Map<String, Object?>>;
        final reviews = values[3] as List<Map<String, Object?>>;
        final minutes =
            (values[4] as List<Map<String, Object?>>).first['n'] as int;
        final stats = values[5] as LearningStats;
        final topicCount = plans.fold<int>(0, (sum, p) => sum + p.topicCount);
        final completed = plans.fold<int>(
          0,
          (sum, p) => sum + p.completedCount,
        );
        return ListView(
          padding: const EdgeInsets.fromLTRB(18, 8, 18, 28),
          children: [
            _WelcomeCard(
              stats: stats,
              completed: completed,
              topicCount: topicCount,
            ),
            const SizedBox(height: 12),
            Row(
              children: [
                Expanded(
                  child: _MetricCard(
                    label: 'Topics done',
                    value: '$completed / $topicCount',
                    icon: Icons.check_circle_outline,
                  ),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: _MetricCard(
                    label: 'Study time',
                    value: '$minutes min',
                    icon: Icons.timer_outlined,
                  ),
                ),
              ],
            ),
            Row(
              children: [
                Expanded(
                  child: _MetricCard(
                    label: 'Reviews due',
                    value: '${reviews.length}',
                    icon: Icons.replay,
                  ),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: _MetricCard(
                    label: 'Cards due',
                    value: '${cards.length}',
                    icon: Icons.style_outlined,
                  ),
                ),
              ],
            ),
            _DailyGoalCard(stats: stats),
            Card(
              child: Padding(
                padding: const EdgeInsets.all(18),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    const _SectionHeading(title: 'This week'),
                    const SizedBox(height: 14),
                    _WeeklyActivity(week: stats.week, goal: stats.goal),
                  ],
                ),
              ),
            ),
            if (reviews.isNotEmpty) ...[
              const SizedBox(height: 12),
              _SectionHeading(
                title: 'Due for review',
                trailing: '${reviews.length}',
              ),
              ...reviews
                  .take(4)
                  .map(
                    (review) =>
                        _DueReviewCard(database: database, review: review),
                  ),
              if (reviews.length > 4)
                Padding(
                  padding: const EdgeInsets.all(8),
                  child: Text('${reviews.length - 4} more reviews are due.'),
                ),
            ],
            const SizedBox(height: 12),
            _ContinueReadingCard(
              unreadCount: unread.length,
              onTap: onOpenShortReads,
            ),
            const SizedBox(height: 16),
            _SectionHeading(
              title: 'Your plans',
              actionLabel: plans.isEmpty ? null : 'View all',
              onAction: onOpenPlans,
            ),
            if (plans.isEmpty)
              Card(
                child: InkWell(
                  borderRadius: BorderRadius.circular(20),
                  onTap: onOpenPlans,
                  child: const Padding(
                    padding: EdgeInsets.all(20),
                    child: Row(
                      children: [
                        Icon(Icons.auto_stories_outlined, size: 28),
                        SizedBox(width: 14),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text('Start a learning plan'),
                              Text('Create one or import your plan JSON.'),
                            ],
                          ),
                        ),
                        Icon(Icons.arrow_forward),
                      ],
                    ),
                  ),
                ),
              )
            else
              ...plans
                  .take(5)
                  .map((plan) => _HomePlanTile(plan: plan, onTap: onOpenPlans)),
          ],
        );
      },
    ),
  );
}

class _DueReviewCard extends StatelessWidget {
  const _DueReviewCard({required this.database, required this.review});

  final AppDatabase database;
  final Map<String, Object?> review;

  @override
  Widget build(BuildContext context) => Card(
    child: Padding(
      padding: const EdgeInsets.all(12),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            review['name'] as String,
            style: Theme.of(context).textTheme.titleMedium,
          ),
          Text(
            [
              review['plan_name'],
              review['parent_name'],
              'Review ${(review['stage'] as int) + 1} of 3',
            ].whereType<String>().join(' · '),
          ),
          const SizedBox(height: 8),
          Row(
            mainAxisAlignment: MainAxisAlignment.end,
            children: [
              TextButton(
                onPressed: () async {
                  try {
                    await database.reviewTopic(review['item_id'] as int, false);
                  } catch (error) {
                    if (context.mounted) _showError(context, error);
                  }
                },
                child: const Text('Review again'),
              ),
              FilledButton.tonal(
                onPressed: () async {
                  try {
                    await database.reviewTopic(review['item_id'] as int, true);
                  } catch (error) {
                    if (context.mounted) _showError(context, error);
                  }
                },
                child: const Text('Remembered'),
              ),
            ],
          ),
        ],
      ),
    ),
  );
}

class _WelcomeCard extends StatelessWidget {
  const _WelcomeCard({
    required this.stats,
    required this.completed,
    required this.topicCount,
  });

  final LearningStats stats;
  final int completed;
  final int topicCount;

  @override
  Widget build(BuildContext context) {
    final primary = Theme.of(context).colorScheme.primary;
    final progress = stats.goal == 0
        ? 0.0
        : (stats.actionsToday / stats.goal).clamp(0, 1).toDouble();
    return Container(
      padding: const EdgeInsets.all(22),
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [
            const Color(0xff183c32),
            Color.lerp(primary, const Color(0xff183c32), .48)!,
          ],
        ),
        borderRadius: BorderRadius.circular(26),
      ),
      child: Row(
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    const Icon(
                      Icons.auto_awesome,
                      size: 15,
                      color: Color(0xffb7e5d5),
                    ),
                    const SizedBox(width: 7),
                    Text(
                      'YOUR LEARNING JOURNEY',
                      style: Theme.of(context).textTheme.labelSmall?.copyWith(
                        color: const Color(0xffb7e5d5),
                        letterSpacing: 1.2,
                        fontWeight: FontWeight.w800,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 12),
                Text(
                  'A little progress\nevery day.',
                  style: Theme.of(context).textTheme.headlineSmall?.copyWith(
                    color: Colors.white,
                    height: 1.1,
                    fontWeight: FontWeight.w800,
                  ),
                ),
                const SizedBox(height: 8),
                Text(
                  '$completed of $topicCount topics completed',
                  style: Theme.of(context).textTheme.bodySmall
                      ?.copyWith(color: Colors.white.withAlpha(205)),
                ),
                if (stats.totals.currentStreak > 0) ...[
                  const SizedBox(height: 12),
                  Row(
                    children: [
                      const Icon(
                        Icons.local_fire_department,
                        color: Color(0xffffca75),
                        size: 18,
                      ),
                      const SizedBox(width: 4),
                      Text(
                        '${stats.totals.currentStreak}-day streak',
                        style: const TextStyle(
                          color: Colors.white,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                    ],
                  ),
                ],
              ],
            ),
          ),
          const SizedBox(width: 14),
          SizedBox(
            width: 82,
            height: 82,
            child: Stack(
              alignment: Alignment.center,
              children: [
                CircularProgressIndicator(
                  value: progress,
                  strokeWidth: 7,
                  backgroundColor: Colors.white.withAlpha(45),
                  valueColor: const AlwaysStoppedAnimation<Color>(
                    Color(0xffa4e3cc),
                  ),
                ),
                Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Text(
                      '${stats.actionsToday}',
                      style: const TextStyle(
                        color: Colors.white,
                        fontWeight: FontWeight.w800,
                        fontSize: 20,
                      ),
                    ),
                    Text(
                      'of ${stats.goal}',
                      style: TextStyle(
                        color: Colors.white.withAlpha(190),
                        fontSize: 11,
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _DailyGoalCard extends StatelessWidget {
  const _DailyGoalCard({required this.stats});

  final LearningStats stats;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final fraction = stats.goal == 0
        ? 0.0
        : (stats.actionsToday / stats.goal).clamp(0, 1).toDouble();
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(18),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Container(
                  width: 38,
                  height: 38,
                  decoration: BoxDecoration(
                    color: theme.colorScheme.primaryContainer,
                    borderRadius: BorderRadius.circular(13),
                  ),
                  child: Icon(
                    Icons.flag_outlined,
                    color: theme.colorScheme.primary,
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        'Daily goal',
                        style: theme.textTheme.titleSmall?.copyWith(
                          fontWeight: FontWeight.w800,
                        ),
                      ),
                      Text(
                        '${stats.actionsToday} of ${stats.goal} learning actions',
                        style: theme.textTheme.bodySmall,
                      ),
                    ],
                  ),
                ),
                Text(
                  '${(fraction * 100).round()}%',
                  style: theme.textTheme.titleMedium?.copyWith(
                    color: theme.colorScheme.primary,
                    fontWeight: FontWeight.w800,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 14),
            ClipRRect(
              borderRadius: BorderRadius.circular(8),
              child: LinearProgressIndicator(
                value: fraction,
                minHeight: 8,
                backgroundColor: theme.colorScheme.surfaceContainerHighest,
              ),
            ),
            const SizedBox(height: 10),
            Text(
              encouragement(
                stats.actionsToday,
                stats.goal,
                stats.totals.currentStreak,
              ),
              style: theme.textTheme.bodySmall,
            ),
          ],
        ),
      ),
    );
  }
}

class _SectionHeading extends StatelessWidget {
  const _SectionHeading({
    required this.title,
    this.trailing,
    this.actionLabel,
    this.onAction,
  });

  final String title;
  final String? trailing;
  final String? actionLabel;
  final VoidCallback? onAction;

  @override
  Widget build(BuildContext context) => Row(
    children: [
      Expanded(
        child: Text(
          title,
          style: Theme.of(context).textTheme.titleLarge
              ?.copyWith(fontWeight: FontWeight.w800),
        ),
      ),
      if (trailing != null)
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
          decoration: BoxDecoration(
            color: Theme.of(context).colorScheme.primaryContainer,
            borderRadius: BorderRadius.circular(20),
          ),
          child: Text(
            trailing!,
            style: TextStyle(
              color: Theme.of(context).colorScheme.primary,
              fontWeight: FontWeight.w800,
            ),
          ),
        ),
      if (actionLabel != null)
        TextButton(onPressed: onAction, child: Text(actionLabel!)),
    ],
  );
}

class _ContinueReadingCard extends StatelessWidget {
  const _ContinueReadingCard({required this.unreadCount, required this.onTap});

  final int unreadCount;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final borderRadius = BorderRadius.circular(22);
    return Material(
      color: Colors.transparent,
      child: InkWell(
        onTap: onTap,
        borderRadius: borderRadius,
        child: Ink(
          padding: const EdgeInsets.all(20),
          decoration: BoxDecoration(
            gradient: const LinearGradient(
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
              colors: [Color(0xff204b3e), Color(0xff17372e)],
            ),
            borderRadius: borderRadius,
          ),
          child: Row(
            children: [
              Container(
                width: 52,
                height: 52,
                decoration: BoxDecoration(
                  color: Colors.white.withAlpha(25),
                  borderRadius: BorderRadius.circular(17),
                ),
                child: const Icon(
                  Icons.menu_book_rounded,
                  color: Color(0xffc7eadc),
                  size: 28,
                ),
              ),
              const SizedBox(width: 14),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    const Text(
                      'Continue reading',
                      style: TextStyle(
                        color: Colors.white,
                        fontSize: 17,
                        fontWeight: FontWeight.w800,
                      ),
                    ),
                    const SizedBox(height: 4),
                    Text(
                      unreadCount == 0
                          ? 'You’re all caught up'
                          : '$unreadCount unread notes ready',
                      style: TextStyle(
                        color: Colors.white.withAlpha(195),
                        fontSize: 13,
                      ),
                    ),
                  ],
                ),
              ),
              const Icon(Icons.arrow_forward_rounded, color: Colors.white),
            ],
          ),
        ),
      ),
    );
  }
}

class _HomePlanTile extends StatelessWidget {
  const _HomePlanTile({required this.plan, required this.onTap});

  final LearningPlan plan;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) => Card(
    child: InkWell(
      borderRadius: BorderRadius.circular(20),
      onTap: onTap,
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Row(
          children: [
            _PlanCover(name: plan.name, width: 54, height: 70),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    plan.name,
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: Theme.of(context).textTheme.titleSmall
                        ?.copyWith(fontWeight: FontWeight.w800),
                  ),
                  const SizedBox(height: 8),
                  Text(
                    '${plan.completedCount} of ${plan.topicCount} topics',
                    style: Theme.of(context).textTheme.bodySmall,
                  ),
                  const SizedBox(height: 6),
                  ClipRRect(
                    borderRadius: BorderRadius.circular(8),
                    child: LinearProgressIndicator(
                      value: plan.progress,
                      minHeight: 6,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(width: 12),
            Text(
              '${(plan.progress * 100).round()}%',
              style: Theme.of(context).textTheme.labelLarge?.copyWith(
                color: Theme.of(context).colorScheme.primary,
                fontWeight: FontWeight.w800,
              ),
            ),
          ],
        ),
      ),
    ),
  );
}

class _MetricCard extends StatelessWidget {
  const _MetricCard({
    required this.label,
    required this.value,
    required this.icon,
  });
  final String label;
  final String value;
  final IconData icon;

  @override
  Widget build(BuildContext context) => Card(
    child: Padding(
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 16),
      child: Row(
        children: [
          Container(
            width: 40,
            height: 40,
            decoration: BoxDecoration(
              color: Theme.of(context).colorScheme.primaryContainer,
              borderRadius: BorderRadius.circular(14),
            ),
            child: Icon(
              icon,
              size: 21,
              color: Theme.of(context).colorScheme.primary,
            ),
          ),
          const SizedBox(width: 11),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  value,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: Theme.of(context).textTheme.titleMedium
                      ?.copyWith(fontWeight: FontWeight.w800),
                ),
                Text(label, style: Theme.of(context).textTheme.bodySmall),
              ],
            ),
          ),
        ],
      ),
    ),
  );
}

class _WeeklyActivity extends StatelessWidget {
  const _WeeklyActivity({required this.week, required this.goal});

  final List<DayActivity> week;
  final int goal;

  @override
  Widget build(BuildContext context) {
    const weekdays = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        for (var index = 0; index < week.length; index++)
          Builder(
            builder: (context) {
              final day = week[index];
              final reached = day.actions >= goal;
              final hasActivity = day.actions > 0;
              final isToday = index == week.length - 1;
              final theme = Theme.of(context);
              return Column(
                children: [
                  Container(
                    width: 38,
                    height: 38,
                    alignment: Alignment.center,
                    decoration: BoxDecoration(
                      color: reached
                          ? theme.colorScheme.primary
                          : hasActivity
                          ? theme.colorScheme.primaryContainer
                          : Colors.transparent,
                      borderRadius: BorderRadius.circular(13),
                      border: Border.all(
                        color: isToday || hasActivity
                            ? theme.colorScheme.primary
                            : theme.colorScheme.outlineVariant,
                        width: isToday && !reached ? 1.5 : .7,
                      ),
                    ),
                    child: reached
                        ? Icon(
                            Icons.check_rounded,
                            color: theme.colorScheme.onPrimary,
                            size: 20,
                          )
                        : hasActivity
                        ? Text(
                            '${day.actions}',
                            style: TextStyle(
                              color: theme.colorScheme.primary,
                              fontWeight: FontWeight.w800,
                              fontSize: 12,
                            ),
                          )
                        : null,
                  ),
                  const SizedBox(height: 6),
                  Text(
                    weekdays[DateTime.parse(day.day).weekday - 1],
                    style: theme.textTheme.labelSmall?.copyWith(
                      color: isToday ? theme.colorScheme.primary : null,
                      fontWeight: isToday ? FontWeight.w800 : null,
                    ),
                  ),
                ],
              );
            },
          ),
      ],
    );
  }
}

class PlansPage extends StatefulWidget {
  const PlansPage({required this.database, super.key});
  final AppDatabase database;

  @override
  State<PlansPage> createState() => _PlansPageState();
}

class _PlansPageState extends State<PlansPage> {
  String _status = 'ACTIVE';
  String _search = '';

  AppDatabase get database => widget.database;

  Future<void> _import(BuildContext context) async {
    try {
      final files = await FilePicker.pickFiles(
        type: FileType.custom,
        allowedExtensions: ['json'],
      );
      if (files.isEmpty) {
        return;
      }
      final bytes = await files.single.readAsBytes();
      await database.importPlanJson(utf8.decode(bytes));
      if (context.mounted) {
        ScaffoldMessenger.of(context)
            .showSnackBar(const SnackBar(content: Text('Plan imported.')));
      }
    } catch (error) {
      if (context.mounted) _showError(context, error);
    }
  }

  Future<void> _create(BuildContext context) async {
    final values = await showDialog<(String, String, String?)>(
      context: context,
      builder: (context) => const _PlanFormDialog(),
    );
    if (values == null) return;
    try {
      await database.createPlan(values.$1, values.$2, targetDate: values.$3);
    } catch (error) {
      if (context.mounted) _showError(context, error);
    }
  }

  Widget _planList(BuildContext context, List<LearningPlan> allPlans) {
    final plans = allPlans.where((plan) {
      final matchesStatus = _status == 'ALL' || plan.status == _status;
      final query = _search.trim().toLowerCase();
      final matchesText =
          query.isEmpty ||
          plan.name.toLowerCase().contains(query) ||
          (plan.description ?? '').toLowerCase().contains(query);
      return matchesStatus && matchesText;
    }).toList();
    final active = allPlans.where((plan) => plan.status == 'ACTIVE').toList();
    final total = active.fold<int>(0, (sum, plan) => sum + plan.topicCount);
    final done = active.fold<int>(0, (sum, plan) => sum + plan.completedCount);
    final progress = total == 0 ? 0.0 : done / total;
    return ListView(
      padding: const EdgeInsets.fromLTRB(18, 8, 18, 24),
      children: [
        Card(
          child: Padding(
            padding: const EdgeInsets.all(20),
            child: Row(
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        'YOUR LEARNING LIBRARY',
                        style: Theme.of(context).textTheme.labelSmall?.copyWith(
                          color: Theme.of(context).colorScheme.primary,
                          letterSpacing: 1.1,
                          fontWeight: FontWeight.w800,
                        ),
                      ),
                      const SizedBox(height: 7),
                      Text(
                        '$done of $total topics complete',
                        style: Theme.of(context).textTheme.titleMedium
                            ?.copyWith(fontWeight: FontWeight.w800),
                      ),
                      const SizedBox(height: 12),
                      ClipRRect(
                        borderRadius: BorderRadius.circular(8),
                        child: LinearProgressIndicator(
                          value: progress,
                          minHeight: 8,
                        ),
                      ),
                      const SizedBox(height: 8),
                      Text(
                        '${active.length} active plan${active.length == 1 ? '' : 's'}',
                        style: Theme.of(context).textTheme.bodySmall,
                      ),
                    ],
                  ),
                ),
                const SizedBox(width: 20),
                SizedBox(
                  width: 68,
                  height: 68,
                  child: Stack(
                    alignment: Alignment.center,
                    children: [
                      CircularProgressIndicator(
                        value: progress,
                        strokeWidth: 7,
                        backgroundColor: Theme.of(context)
                            .colorScheme
                            .surfaceContainerHighest,
                      ),
                      Text(
                        '${(progress * 100).round()}%',
                        style: Theme.of(context).textTheme.labelLarge
                            ?.copyWith(fontWeight: FontWeight.w800),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
        ),
        TextField(
          decoration: const InputDecoration(
            hintText: 'Find a plan',
            prefixIcon: Icon(Icons.search),
            border: OutlineInputBorder(),
          ),
          onChanged: (value) => setState(() => _search = value),
        ),
        const SizedBox(height: 8),
        Wrap(
          spacing: 8,
          children: [
            for (final entry in const [
              ('ACTIVE', 'Active'),
              ('ARCHIVED', 'Archived'),
              ('ALL', 'All'),
            ])
              ChoiceChip(
                label: Text(entry.$2),
                selected: _status == entry.$1,
                onSelected: (_) => setState(() => _status = entry.$1),
              ),
          ],
        ),
        const SizedBox(height: 8),
        if (plans.isEmpty)
          _EmptyState(
            icon: Icons.account_tree_outlined,
            title: _search.isNotEmpty ? 'No plan matches' : 'No learning plans',
            message: _search.isNotEmpty
                ? 'Try another name or description.'
                : 'Create a plan or import a Learning Tracker plan JSON file.',
            action: _search.isEmpty
                ? FilledButton.icon(
                    onPressed: () => _create(context),
                    icon: const Icon(Icons.add),
                    label: const Text('Create plan'),
                  )
                : null,
          )
        else
          for (final plan in plans)
            _PlanListCard(
              plan: plan,
              onTap: () => Navigator.of(context).push(
                MaterialPageRoute<void>(
                  builder: (_) =>
                      PlanDetailPage(database: database, planId: plan.id),
                ),
              ),
            ),
      ],
    );
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(
      title: const Text('Plans'),
      actions: [
        IconButton(
          tooltip: 'Import JSON plan',
          onPressed: () => _import(context),
          icon: const Icon(Icons.file_upload_outlined),
        ),
        IconButton(
          tooltip: 'Create plan',
          onPressed: () => _create(context),
          icon: const Icon(Icons.add),
        ),
      ],
    ),
    body: _AsyncView<List<LearningPlan>>(
      database: database,
      load: () => database.plans(),
      builder: _planList,
    ),
  );
}

class _PlanListCard extends StatelessWidget {
  const _PlanListCard({required this.plan, required this.onTap});

  final LearningPlan plan;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return Card(
      child: InkWell(
        borderRadius: BorderRadius.circular(20),
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.all(14),
          child: Row(
            children: [
              _PlanCover(name: plan.name, width: 58, height: 78),
              const SizedBox(width: 14),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      plan.name,
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                      style: theme.textTheme.titleSmall?.copyWith(
                        fontWeight: FontWeight.w800,
                      ),
                    ),
                    if ((plan.description ?? '').isNotEmpty) ...[
                      const SizedBox(height: 3),
                      Text(
                        plan.description!,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: theme.textTheme.bodySmall,
                      ),
                    ],
                    const SizedBox(height: 10),
                    ClipRRect(
                      borderRadius: BorderRadius.circular(8),
                      child: LinearProgressIndicator(
                        value: plan.progress,
                        minHeight: 6,
                      ),
                    ),
                    const SizedBox(height: 6),
                    Text(
                      '${plan.completedCount}/${plan.topicCount} topics${plan.targetDate == null ? '' : ' · due ${plan.targetDate}'}',
                      style: theme.textTheme.labelSmall,
                    ),
                  ],
                ),
              ),
              const SizedBox(width: 10),
              Container(
                width: 34,
                height: 34,
                decoration: BoxDecoration(
                  color: theme.colorScheme.surfaceContainerHighest,
                  shape: BoxShape.circle,
                ),
                child: Icon(
                  Icons.chevron_right_rounded,
                  color: theme.colorScheme.onSurfaceVariant,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _PlanFormDialog extends StatefulWidget {
  const _PlanFormDialog({this.plan});
  final LearningPlan? plan;

  @override
  State<_PlanFormDialog> createState() => _PlanFormDialogState();
}

class _PlanFormDialogState extends State<_PlanFormDialog> {
  final _name = TextEditingController();
  final _description = TextEditingController();
  final _targetDate = TextEditingController();

  @override
  void initState() {
    super.initState();
    _name.text = widget.plan?.name ?? '';
    _description.text = widget.plan?.description ?? '';
    _targetDate.text = widget.plan?.targetDate ?? '';
  }

  @override
  void dispose() {
    _name.dispose();
    _description.dispose();
    _targetDate.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => AlertDialog(
    title: Text(widget.plan == null ? 'New learning plan' : 'Edit plan'),
    content: SingleChildScrollView(
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          TextField(
            controller: _name,
            autofocus: widget.plan == null,
            maxLength: 200,
            decoration: const InputDecoration(labelText: 'Name'),
          ),
          TextField(
            controller: _description,
            maxLength: 4000,
            maxLines: 3,
            decoration: const InputDecoration(labelText: 'Description'),
          ),
          TextField(
            controller: _targetDate,
            decoration: const InputDecoration(
              labelText: 'Finish by (optional)',
              hintText: 'YYYY-MM-DD',
            ),
          ),
        ],
      ),
    ),
    actions: [
      TextButton(
        onPressed: () => Navigator.pop(context),
        child: const Text('Cancel'),
      ),
      FilledButton(
        onPressed: () {
          if (_name.text.trim().isNotEmpty) {
            Navigator.pop(context, (
              _name.text,
              _description.text,
              _targetDate.text.trim().isEmpty ? null : _targetDate.text.trim(),
            ));
          }
        },
        child: Text(widget.plan == null ? 'Create' : 'Save'),
      ),
    ],
  );
}

int _checkableTopicCount(LearningItem item, {bool completedOnly = false}) {
  final own = item.isTopic && item.isLeaf && (!completedOnly || item.completed)
      ? 1
      : 0;
  return item.children.fold<int>(
    own,
    (count, child) =>
        count + _checkableTopicCount(child, completedOnly: completedOnly),
  );
}

bool _treeItemDone(LearningItem item) {
  if (item.isTopic && item.isLeaf) return item.completed;
  final total = _checkableTopicCount(item);
  return total > 0 && _checkableTopicCount(item, completedOnly: true) == total;
}

Set<int> _parentItemIds(List<LearningItem> items) {
  final ids = <int>{};
  void visit(List<LearningItem> nodes) {
    for (final item in nodes) {
      if (item.children.isNotEmpty) {
        ids.add(item.id);
        visit(item.children);
      }
    }
  }

  visit(items);
  return ids;
}

typedef _PlanVisibleRow = ({LearningItem item, int depth});

class PlanDetailPage extends StatefulWidget {
  const PlanDetailPage({
    required this.database,
    required this.planId,
    super.key,
  });
  final AppDatabase database;
  final int planId;

  @override
  State<PlanDetailPage> createState() => _PlanDetailPageState();
}

class _PlanDetailPageState extends State<PlanDetailPage> {
  AppDatabase get database => widget.database;
  int get planId => widget.planId;
  bool _hideCompleted = false;
  Set<int>? _expandedIds;

  Set<int> _initialExpanded(List<LearningItem> items) => {
    for (final item in items)
      if (item.children.isNotEmpty) item.id,
  };

  List<_PlanVisibleRow> _visibleRows(List<LearningItem> items) {
    final expanded = _expandedIds ?? _initialExpanded(items);
    final rows = <_PlanVisibleRow>[];
    void visit(List<LearningItem> nodes, int depth) {
      for (final item in nodes) {
        if (_hideCompleted && _treeItemDone(item)) continue;
        rows.add((item: item, depth: depth));
        if (item.children.isNotEmpty && expanded.contains(item.id)) {
          visit(item.children, depth + 1);
        }
      }
    }

    visit(items, 0);
    return rows;
  }

  void _toggleExpanded(int itemId, List<LearningItem> items) {
    final next = Set<int>.of(_expandedIds ?? _initialExpanded(items));
    if (!next.add(itemId)) next.remove(itemId);
    setState(() => _expandedIds = next);
  }

  void _setExpanded(List<LearningItem> items, {required bool expanded}) {
    setState(() {
      _expandedIds = expanded ? _parentItemIds(items) : <int>{};
    });
  }

  Future<void> _toggleCompleted(LearningItem item) async {
    try {
      await database.setCompleted(item.id, !item.completed);
    } catch (error) {
      if (mounted) _showError(context, error);
    }
  }

  Future<void> _toggleShortRead(LearningPlan plan, bool included) async {
    try {
      await database.setShortReadPlanIncluded(plan.id, included);
    } catch (error) {
      if (mounted) _showError(context, error);
    }
  }

  Future<void> _addItem(
    BuildContext context,
    int? parentId, {
    int? position,
  }) async {
    final values = await showDialog<_ItemFormValues>(
      context: context,
      builder: (context) => const _ItemFormDialog(),
    );
    if (values == null) return;
    try {
      await database.createItem(
        planId,
        parentId,
        values.type,
        values.name,
        values.description,
        priority: values.priority,
        position: position,
      );
    } catch (error) {
      if (context.mounted) _showError(context, error);
    }
  }

  Future<void> _editPlan(BuildContext context, LearningPlan plan) async {
    final values = await showDialog<(String, String, String?)>(
      context: context,
      builder: (context) => _PlanFormDialog(plan: plan),
    );
    if (values == null) return;
    try {
      await database.updatePlan(
        plan.id,
        name: values.$1,
        description: values.$2,
        targetDate: values.$3,
        status: plan.status,
        version: plan.version,
      );
    } catch (error) {
      if (context.mounted) _showError(context, error);
    }
  }

  Future<void> _deletePlan(BuildContext context, LearningPlan plan) async {
    final controller = TextEditingController();
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text('Delete “${plan.name}”?'),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'This permanently deletes ${plan.topicCount} topics, notes, flashcards, and history. Type the plan name to confirm.',
            ),
            TextField(controller: controller, autofocus: true),
          ],
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('Cancel'),
          ),
          ListenableBuilder(
            listenable: controller,
            builder: (context, _) => TextButton(
              onPressed: controller.text.trim() == plan.name
                  ? () => Navigator.pop(context, true)
                  : null,
              child: const Text('Delete'),
            ),
          ),
        ],
      ),
    );
    controller.dispose();
    if (confirmed != true) return;
    try {
      await database.deletePlan(plan.id);
      if (context.mounted) Navigator.of(context).pop();
    } catch (error) {
      if (context.mounted) _showError(context, error);
    }
  }

  @override
  Widget build(BuildContext context) => _AsyncView<List<Object?>>(
    database: database,
    loadKey: planId,
    load: () async => [
      await database.plan(planId),
      await database.tree(planId),
      await database.isShortReadPlanIncluded(planId),
    ],
    builder: (context, result) {
      final plan = result[0] as LearningPlan?;
      final items = result[1] as List<LearningItem>;
      final shortReadIncluded = result[2] as bool;
      if (plan == null) {
        return const Scaffold(
          body: _EmptyState(
            icon: Icons.error_outline,
            title: 'Plan not found',
            message: 'It may have been deleted.',
          ),
        );
      }
      final visibleRows = _visibleRows(items);
      return Scaffold(
        appBar: AppBar(
          title: Text(plan.name, maxLines: 1, overflow: TextOverflow.ellipsis),
          actions: [
            IconButton(
              tooltip: 'Add a top-level item',
              onPressed: () => _addItem(context, null),
              icon: const Icon(Icons.add),
            ),
            PopupMenuButton<String>(
              onSelected: (value) async {
                try {
                  if (value == 'archive') {
                    await database.setPlanStatus(
                      planId,
                      plan.status == 'ACTIVE' ? 'ARCHIVED' : 'ACTIVE',
                    );
                  } else if (value == 'edit') {
                    await _editPlan(context, plan);
                  } else if (value == 'delete') {
                    await _deletePlan(context, plan);
                  } else if (value == 'export') {
                    await _exportPlan(context, database, planId, plan.name);
                  } else if (value == 'csv') {
                    await _exportPlanCsv(context, database, planId, plan.name);
                  } else if (value == 'sync') {
                    await Navigator.of(context).push(
                      MaterialPageRoute<void>(
                        builder: (_) => SyncPage(database: database),
                      ),
                    );
                  }
                } catch (error) {
                  if (context.mounted) _showError(context, error);
                }
              },
              itemBuilder: (_) => [
                const PopupMenuItem(value: 'edit', child: Text('Edit plan')),
                PopupMenuItem(
                  value: 'archive',
                  child: Text(
                    plan.status == 'ACTIVE' ? 'Archive plan' : 'Activate plan',
                  ),
                ),
                const PopupMenuItem(
                  value: 'export',
                  child: Text('Export JSON'),
                ),
                const PopupMenuItem(value: 'csv', child: Text('Export as CSV')),
                const PopupMenuItem(
                  value: 'sync',
                  child: Text('Sync with computer'),
                ),
                const PopupMenuItem(
                  value: 'delete',
                  child: Text('Delete plan…'),
                ),
              ],
            ),
          ],
        ),
        body: ListView.builder(
          itemCount: visibleRows.length + 1 + (visibleRows.isEmpty ? 1 : 0),
          itemBuilder: (context, index) {
            if (index == 0) {
              return _PlanDetailHeader(
                plan: plan,
                shortReadIncluded: shortReadIncluded,
                hideCompleted: _hideCompleted,
                onShortReadChanged: (value) => _toggleShortRead(plan, value),
                onHideCompleted: (value) =>
                    setState(() => _hideCompleted = value),
                onExpandAll: () => _setExpanded(items, expanded: true),
                onCollapseAll: () => _setExpanded(items, expanded: false),
              );
            }
            if (visibleRows.isEmpty && index == 1) {
              return _EmptyState(
                icon: Icons.check_circle_outline,
                title: _hideCompleted
                    ? 'Everything here is done'
                    : 'This plan is empty',
                message: _hideCompleted
                    ? 'Nice work.'
                    : 'Add an item to begin.',
              );
            }
            if (index == visibleRows.length + 1) return const SizedBox.shrink();
            final row = visibleRows[index - 1];
            final expanded = (_expandedIds ?? _initialExpanded(items)).contains(
              row.item.id,
            );
            return _ItemTreeTile(
              database: database,
              item: row.item,
              depth: row.depth,
              expanded: expanded,
              onToggleExpanded: () => _toggleExpanded(row.item.id, items),
              onToggleCompleted: () => _toggleCompleted(row.item),
            );
          },
        ),
      );
    },
  );
}

class _PlanDetailHeader extends StatelessWidget {
  const _PlanDetailHeader({
    required this.plan,
    required this.shortReadIncluded,
    required this.hideCompleted,
    required this.onShortReadChanged,
    required this.onHideCompleted,
    required this.onExpandAll,
    required this.onCollapseAll,
  });

  final LearningPlan plan;
  final bool shortReadIncluded;
  final bool hideCompleted;
  final ValueChanged<bool> onShortReadChanged;
  final ValueChanged<bool> onHideCompleted;
  final VoidCallback onExpandAll;
  final VoidCallback onCollapseAll;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final scheme = theme.colorScheme;
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        border: Border(bottom: BorderSide(color: scheme.outlineVariant)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.center,
            children: [
              _PlanCover(name: plan.name, width: 78, height: 104),
              const SizedBox(width: 16),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      plan.name,
                      maxLines: 3,
                      overflow: TextOverflow.ellipsis,
                      style: theme.textTheme.titleLarge?.copyWith(
                        fontFamily: 'serif',
                        fontWeight: FontWeight.w800,
                        height: 1.15,
                      ),
                    ),
                    if ((plan.description ?? '').isNotEmpty) ...[
                      const SizedBox(height: 4),
                      Text(
                        plan.description!,
                        maxLines: 2,
                        overflow: TextOverflow.ellipsis,
                        style: theme.textTheme.bodySmall?.copyWith(
                          color: scheme.onSurfaceVariant,
                        ),
                      ),
                    ],
                    const SizedBox(height: 7),
                    Text.rich(
                      TextSpan(
                        children: [
                          TextSpan(
                            text: plan.topicCount == 0
                                ? 'N/A'
                                : '${(plan.progress * 100).round()}%',
                            style: TextStyle(
                              color: scheme.primary,
                              fontWeight: FontWeight.w900,
                              fontSize: 16,
                            ),
                          ),
                          TextSpan(
                            text:
                                '  ${plan.completedCount} of ${plan.topicCount} topics${plan.status == 'ARCHIVED' ? ' · archived' : ''}',
                            style: TextStyle(
                              color: scheme.onSurfaceVariant,
                              fontSize: 12,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
          const SizedBox(height: 12),
          ClipRRect(
            borderRadius: BorderRadius.circular(4),
            child: LinearProgressIndicator(
              value: plan.progress,
              minHeight: 6,
              backgroundColor: scheme.surfaceContainerHighest,
            ),
          ),
          if (plan.targetDate != null) _TargetPaceCard(plan: plan),
          const SizedBox(height: 10),
          Row(
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Include in Short Read',
                      style: theme.textTheme.titleSmall?.copyWith(
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    Text(
                      'Allow topics from this plan in home recommendations',
                      style: theme.textTheme.bodySmall?.copyWith(
                        color: scheme.onSurfaceVariant,
                      ),
                    ),
                  ],
                ),
              ),
              Text(
                shortReadIncluded ? 'Yes' : 'No',
                style: theme.textTheme.labelLarge?.copyWith(
                  color: scheme.onSurfaceVariant,
                  fontWeight: FontWeight.w700,
                ),
              ),
              Switch(value: shortReadIncluded, onChanged: onShortReadChanged),
            ],
          ),
          const SizedBox(height: 8),
          Wrap(
            spacing: 8,
            children: [
              FilterChip(
                label: const Text('Hide done'),
                selected: hideCompleted,
                onSelected: onHideCompleted,
              ),
              ActionChip(
                label: const Text('Expand all'),
                onPressed: onExpandAll,
              ),
              ActionChip(
                label: const Text('Collapse all'),
                onPressed: onCollapseAll,
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _TargetPaceCard extends StatelessWidget {
  const _TargetPaceCard({required this.plan});

  final LearningPlan plan;

  @override
  Widget build(BuildContext context) {
    final targetDate = DateTime.tryParse(plan.targetDate ?? '');
    if (targetDate == null) return const SizedBox.shrink();
    final now = DateTime.now();
    final today = DateTime(now.year, now.month, now.day);
    final target = DateTime(targetDate.year, targetDate.month, targetDate.day);
    final remaining = (plan.topicCount - plan.completedCount).clamp(
      0,
      plan.topicCount,
    );
    final daysLeft = target.difference(today).inDays + 1;
    final text = remaining == 0
        ? 'All topics complete.'
        : daysLeft < 1
        ? '$remaining topics remain; target date passed ${-daysLeft + 1} days ago.'
        : 'Complete about ${(remaining / daysLeft).ceil()} topic${remaining == 1 ? '' : 's'} per day to meet your target.';
    final theme = Theme.of(context);
    final color = daysLeft < 0
        ? theme.colorScheme.error
        : remaining == 0
        ? theme.colorScheme.primary
        : theme.colorScheme.tertiary;
    return Padding(
      padding: const EdgeInsets.only(top: 10),
      child: Wrap(
        crossAxisAlignment: WrapCrossAlignment.center,
        spacing: 6,
        runSpacing: 4,
        children: [
          Icon(Icons.calendar_today_outlined, size: 15, color: color),
          Text(
            remaining == 0
                ? 'Done'
                : daysLeft < 0
                ? 'Overdue'
                : 'Target',
            style: theme.textTheme.labelMedium?.copyWith(
              color: color,
              fontWeight: FontWeight.w700,
            ),
          ),
          Text(
            '${plan.targetDate} · $text',
            style: theme.textTheme.bodySmall?.copyWith(
              color: theme.colorScheme.onSurfaceVariant,
            ),
          ),
        ],
      ),
    );
  }
}

class _ItemFormValues {
  const _ItemFormValues({
    required this.type,
    required this.name,
    required this.description,
    required this.priority,
  });
  final String type;
  final String name;
  final String description;
  final String? priority;
}

class _ItemFormDialog extends StatefulWidget {
  const _ItemFormDialog({this.item});
  final LearningItem? item;

  @override
  State<_ItemFormDialog> createState() => _ItemFormDialogState();
}

class _ItemFormDialogState extends State<_ItemFormDialog> {
  final _name = TextEditingController();
  final _description = TextEditingController();
  String _type = 'TOPIC';
  String? _priority;

  @override
  void initState() {
    super.initState();
    _name.text = widget.item?.name ?? '';
    _description.text = widget.item?.description ?? '';
    _type = widget.item?.type ?? 'TOPIC';
    _priority = widget.item?.priority;
  }

  @override
  void dispose() {
    _name.dispose();
    _description.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => AlertDialog(
    title: Text(widget.item == null ? 'Add to plan' : 'Edit item'),
    content: Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        DropdownButtonFormField<String>(
          initialValue: _type,
          decoration: const InputDecoration(labelText: 'Type'),
          items: const [
            DropdownMenuItem(value: 'MODULE', child: Text('Module')),
            DropdownMenuItem(value: 'TOPIC', child: Text('Topic')),
          ],
          onChanged: (value) => setState(() => _type = value ?? 'MODULE'),
        ),
        TextField(
          controller: _name,
          autofocus: widget.item == null,
          maxLength: 300,
          decoration: const InputDecoration(labelText: 'Name'),
        ),
        TextField(
          controller: _description,
          maxLength: 4000,
          maxLines: 3,
          decoration: const InputDecoration(labelText: 'Description'),
        ),
        DropdownButtonFormField<String?>(
          initialValue: _priority,
          decoration: const InputDecoration(labelText: 'Priority'),
          items: const [
            DropdownMenuItem<String?>(value: null, child: Text('No priority')),
            DropdownMenuItem<String?>(value: 'MUST', child: Text('Must')),
            DropdownMenuItem<String?>(value: 'SHOULD', child: Text('Should')),
            DropdownMenuItem<String?>(value: 'NICE', child: Text('Nice')),
          ],
          onChanged: (value) => setState(() => _priority = value),
        ),
      ],
    ),
    actions: [
      TextButton(
        onPressed: () => Navigator.pop(context),
        child: const Text('Cancel'),
      ),
      FilledButton(
        onPressed: () {
          if (_name.text.trim().isNotEmpty) {
            Navigator.pop(
              context,
              _ItemFormValues(
                type: _type,
                name: _name.text,
                description: _description.text,
                priority: _priority,
              ),
            );
          }
        },
        child: Text(widget.item == null ? 'Add' : 'Save'),
      ),
    ],
  );
}

class _PriorityBadge extends StatelessWidget {
  const _PriorityBadge({required this.priority});

  final String priority;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final label = switch (priority) {
      'MUST' => 'Must',
      'SHOULD' => 'Should',
      'NICE' => 'Nice',
      _ => priority,
    };
    final foreground = switch (priority) {
      'MUST' =>
        theme.brightness == Brightness.dark
            ? const Color(0xfff87171)
            : const Color(0xffdc2626),
      'SHOULD' =>
        theme.brightness == Brightness.dark
            ? const Color(0xfffbbf24)
            : const Color(0xffd97706),
      'NICE' =>
        theme.brightness == Brightness.dark
            ? const Color(0xff38bdf8)
            : const Color(0xff0369a1),
      _ => theme.colorScheme.onSurfaceVariant,
    };
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
      decoration: BoxDecoration(
        color: theme.colorScheme.primaryContainer,
        borderRadius: BorderRadius.circular(20),
      ),
      child: Text(
        label,
        style: theme.textTheme.labelSmall?.copyWith(
          color: foreground,
          fontSize: 10,
          fontWeight: FontWeight.w700,
        ),
      ),
    );
  }
}

class _ItemTreeTile extends StatefulWidget {
  const _ItemTreeTile({
    required this.database,
    required this.item,
    required this.depth,
    required this.expanded,
    required this.onToggleExpanded,
    required this.onToggleCompleted,
  });
  final AppDatabase database;
  final LearningItem item;
  final int depth;
  final bool expanded;
  final VoidCallback onToggleExpanded;
  final VoidCallback onToggleCompleted;

  @override
  State<_ItemTreeTile> createState() => _ItemTreeTileState();
}

class _ItemTreeTileState extends State<_ItemTreeTile> {
  @override
  Widget build(BuildContext context) {
    final item = widget.item;
    final hasChildren = item.children.isNotEmpty;
    final theme = Theme.of(context);
    final scheme = theme.colorScheme;
    final checkable = item.isTopic && item.isLeaf;
    final topicCount = _checkableTopicCount(item);
    final completedCount = _checkableTopicCount(item, completedOnly: true);
    final done = _treeItemDone(item);
    return Container(
      constraints: const BoxConstraints(minHeight: 54),
      padding: EdgeInsets.only(
        left: 8 + widget.depth * 18,
        right: 12,
        top: 5,
        bottom: 5,
      ),
      decoration: BoxDecoration(
        border: Border(bottom: BorderSide(color: scheme.outlineVariant)),
      ),
      child: Row(
        children: [
          if (hasChildren)
            IconButton(
              tooltip: widget.expanded
                  ? 'Collapse ${item.name}'
                  : 'Expand ${item.name}',
              onPressed: widget.onToggleExpanded,
              visualDensity: VisualDensity.compact,
              constraints: const BoxConstraints.tightFor(width: 32, height: 40),
              padding: EdgeInsets.zero,
              icon: Icon(
                widget.expanded
                    ? Icons.keyboard_arrow_down_rounded
                    : Icons.keyboard_arrow_right_rounded,
                size: 21,
                color: scheme.onSurfaceVariant,
              ),
            )
          else
            const SizedBox(width: 32),
          if (checkable)
            IconButton(
              tooltip: item.completed ? 'Mark not done' : 'Mark as done',
              onPressed: widget.onToggleCompleted,
              visualDensity: VisualDensity.compact,
              constraints: const BoxConstraints.tightFor(width: 36, height: 40),
              padding: EdgeInsets.zero,
              icon: Icon(
                item.completed
                    ? Icons.check_box_rounded
                    : Icons.check_box_outline_blank_rounded,
                size: 23,
                color: item.completed
                    ? scheme.primary
                    : scheme.onSurfaceVariant.withAlpha(160),
              ),
            ),
          Expanded(
            child: InkWell(
              onTap: () => Navigator.of(context).push(
                MaterialPageRoute<void>(
                  builder: (_) =>
                      TopicPage(database: widget.database, itemId: item.id),
                ),
              ),
              child: Padding(
                padding: const EdgeInsets.symmetric(vertical: 5),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Wrap(
                      crossAxisAlignment: WrapCrossAlignment.center,
                      spacing: 6,
                      runSpacing: 2,
                      children: [
                        Text(
                          item.name,
                          style: theme.textTheme.bodyLarge?.copyWith(
                            color: done
                                ? scheme.onSurfaceVariant
                                : scheme.onSurface,
                            fontWeight: item.type == 'MODULE'
                                ? FontWeight.w600
                                : FontWeight.w400,
                            decoration: checkable && item.completed
                                ? TextDecoration.lineThrough
                                : null,
                          ),
                        ),
                        if (item.priority != null)
                          _PriorityBadge(priority: item.priority!),
                        if (item.hasNotes)
                          Icon(
                            Icons.description_outlined,
                            size: 15,
                            color: scheme.onSurfaceVariant,
                          ),
                        if (item.flashcardCount > 0)
                          Text(
                            '${item.flashcardCount} cards',
                            style: theme.textTheme.labelSmall?.copyWith(
                              color: scheme.onSurfaceVariant,
                            ),
                          ),
                      ],
                    ),
                    if (hasChildren) ...[
                      const SizedBox(height: 3),
                      Row(
                        children: [
                          SizedBox(
                            width: 160,
                            child: ClipRRect(
                              borderRadius: BorderRadius.circular(3),
                              child: LinearProgressIndicator(
                                value: topicCount == 0
                                    ? 0
                                    : completedCount / topicCount,
                                minHeight: 4,
                              ),
                            ),
                          ),
                          const SizedBox(width: 7),
                          Text(
                            topicCount == 0
                                ? 'N/A'
                                : '${(completedCount * 100 / topicCount).round()}% · $completedCount/$topicCount',
                            style: theme.textTheme.labelSmall?.copyWith(
                              color: scheme.onSurfaceVariant,
                            ),
                          ),
                        ],
                      ),
                    ] else if (item.type == 'MODULE')
                      Text(
                        'Empty module · N/A',
                        style: theme.textTheme.labelSmall?.copyWith(
                          color: scheme.onSurfaceVariant,
                        ),
                      ),
                  ],
                ),
              ),
            ),
          ),
          PopupMenuButton<String>(
            tooltip: 'Actions for ${item.name}',
            onSelected: _onAction,
            icon: Icon(
              Icons.more_vert,
              size: 19,
              color: scheme.onSurfaceVariant,
            ),
            itemBuilder: (_) => const [
              PopupMenuItem(value: 'edit', child: Text('Edit')),
              PopupMenuItem(value: 'add-child', child: Text('Add a sub-item')),
              PopupMenuItem(
                value: 'add-after',
                child: Text('Add an item after this'),
              ),
              PopupMenuItem(value: 'up', child: Text('Move up')),
              PopupMenuItem(value: 'down', child: Text('Move down')),
              PopupMenuItem(value: 'move', child: Text('Move to…')),
              PopupMenuItem(value: 'delete', child: Text('Delete')),
            ],
          ),
        ],
      ),
    );
  }

  Future<void> _onAction(String action) async {
    final item = widget.item;
    try {
      if (action == 'edit') {
        final values = await showDialog<_ItemFormValues>(
          context: context,
          builder: (_) => _ItemFormDialog(item: item),
        );
        if (values == null) return;
        await widget.database.updateItem(
          item.id,
          name: values.name,
          type: values.type,
          description: values.description,
          priority: values.priority,
          version: item.version,
        );
      } else if (action == 'add-child' || action == 'add-after') {
        final position = action == 'add-after'
            ? (await widget.database.siblingPosition(item.id))!['index']! + 1
            : null;
        if (!mounted) return;
        final parentId = action == 'add-after' ? item.parentId : item.id;
        final values = await showDialog<_ItemFormValues>(
          context: context,
          builder: (_) => const _ItemFormDialog(),
        );
        if (values == null) return;
        await widget.database.createItem(
          item.planId,
          parentId,
          values.type,
          values.name,
          values.description,
          priority: values.priority,
          position: position,
        );
      } else if (action == 'up' || action == 'down') {
        final position = await widget.database.siblingPosition(item.id);
        if (position == null) return;
        final next = position['index']! + (action == 'up' ? -1 : 1);
        if (next >= 0 && next < position['count']!) {
          await widget.database.reorderItem(item.id, next);
        }
      } else if (action == 'move') {
        final targets = await widget.database.moveTargets(item.id);
        if (!mounted) return;
        final target = await showDialog<(bool, int?)>(
          context: context,
          builder: (context) => SimpleDialog(
            title: const Text('Move item to…'),
            children: [
              for (final option in targets)
                SimpleDialogOption(
                  onPressed: () =>
                      Navigator.pop(context, (true, option['id'] as int?)),
                  child: Padding(
                    padding: EdgeInsets.only(
                      left: (option['depth'] as int) * 12,
                    ),
                    child: Text(option['name'] as String),
                  ),
                ),
            ],
          ),
        );
        if (target?.$1 == true) {
          await widget.database.moveItem(item.id, target!.$2);
        }
      } else if (action == 'delete') {
        final count = await widget.database.descendantCount(item.id);
        if (!mounted) return;
        final remove = await showDialog<bool>(
          context: context,
          builder: (context) => AlertDialog(
            title: Text('Delete “${item.name}”?'),
            content: Text(
              count == 0
                  ? 'Its note, flashcards, and history will also be deleted.'
                  : 'This also deletes $count sub-items, their notes, flashcards, and history.',
            ),
            actions: [
              TextButton(
                onPressed: () => Navigator.pop(context, false),
                child: const Text('Cancel'),
              ),
              TextButton(
                onPressed: () => Navigator.pop(context, true),
                child: const Text('Delete'),
              ),
            ],
          ),
        );
        if (remove == true) await widget.database.deleteItem(item.id);
      }
    } catch (error) {
      if (mounted) _showError(context, error);
    }
  }
}

class TopicPage extends StatelessWidget {
  const TopicPage({required this.database, required this.itemId, super.key});
  final AppDatabase database;
  final int itemId;

  @override
  Widget build(BuildContext context) => _AsyncView<List<Object?>>(
    database: database,
    loadKey: itemId,
    load: () async => [
      await database.item(itemId),
      await database.note(itemId),
      await database.isRead(itemId),
      await database.tagsForItem(itemId),
      await database.allTags(),
      await database.linksForItem(itemId),
      await database.minutesForItem(itemId),
      await database.confidenceForItem(itemId),
      await database.backlinksForItem(itemId),
      await database.itemPath(itemId),
    ],
    builder: (context, values) {
      final item = values[0] as LearningItem?;
      final note = values[1] as Map<String, Object?>?;
      final read = values[2] as bool;
      final tags = values[3] as List<String>;
      final allTags = values[4] as List<String>;
      final links = values[5] as List<Map<String, Object?>>;
      final minutes = values[6] as int;
      final confidence = values[7] as int?;
      final backlinks = values[8] as List<Map<String, Object?>>;
      final path = values[9] as String;
      if (item == null) {
        return const Scaffold(
          body: _EmptyState(
            icon: Icons.error_outline,
            title: 'Topic not found',
            message: 'It may have been deleted.',
          ),
        );
      }
      return Scaffold(
        appBar: AppBar(
          title: Text(item.type == 'MODULE' ? 'Module' : 'Topic'),
          actions: [
            PopupMenuButton<String>(
              onSelected: (action) async {
                try {
                  if (action == 'edit') {
                    final values = await showDialog<_ItemFormValues>(
                      context: context,
                      builder: (_) => _ItemFormDialog(item: item),
                    );
                    if (values != null) {
                      await database.updateItem(
                        item.id,
                        name: values.name,
                        type: values.type,
                        description: values.description,
                        priority: values.priority,
                        version: item.version,
                      );
                    }
                  } else if (action == 'delete') {
                    final count = await database.descendantCount(item.id);
                    if (!context.mounted) return;
                    final remove = await showDialog<bool>(
                      context: context,
                      builder: (context) => AlertDialog(
                        title: Text('Delete “${item.name}”?'),
                        content: Text(
                          'This permanently removes the item${count == 0 ? '' : ' and $count sub-items'}, notes, cards, and history.',
                        ),
                        actions: [
                          TextButton(
                            onPressed: () => Navigator.pop(context, false),
                            child: const Text('Cancel'),
                          ),
                          TextButton(
                            onPressed: () => Navigator.pop(context, true),
                            child: const Text('Delete'),
                          ),
                        ],
                      ),
                    );
                    if (remove == true) {
                      await database.deleteItem(item.id);
                      if (context.mounted) Navigator.of(context).pop();
                    }
                  }
                } catch (error) {
                  if (context.mounted) _showError(context, error);
                }
              },
              itemBuilder: (_) => const [
                PopupMenuItem(value: 'edit', child: Text('Edit item')),
                PopupMenuItem(value: 'delete', child: Text('Delete item')),
              ],
            ),
          ],
        ),
        body: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            Text(
              path.isEmpty ? item.name : path,
              style: Theme.of(context).textTheme.bodySmall,
            ),
            const SizedBox(height: 8),
            Wrap(
              crossAxisAlignment: WrapCrossAlignment.center,
              spacing: 8,
              runSpacing: 4,
              children: [
                Text(
                  item.name,
                  style: Theme.of(context).textTheme.headlineSmall,
                ),
                if (item.priority != null)
                  _PriorityBadge(priority: item.priority!),
              ],
            ),
            if ((item.description ?? '').isNotEmpty)
              Text(
                item.description!,
                style: Theme.of(context).textTheme.titleMedium,
              ),
            const SizedBox(height: 12),
            Wrap(
              spacing: 8,
              runSpacing: 8,
              children: [
                OutlinedButton.icon(
                  onPressed: note == null || read
                      ? null
                      : () => database.markRead(itemId),
                  icon: Icon(
                    read ? Icons.visibility : Icons.visibility_outlined,
                  ),
                  label: Text(read ? 'Read' : 'Mark as read'),
                ),
                FilledButton.tonalIcon(
                  onPressed: item.isLeaf
                      ? () async {
                          try {
                            await database.setCompleted(
                              itemId,
                              !item.completed,
                            );
                          } catch (error) {
                            if (context.mounted) _showError(context, error);
                          }
                        }
                      : null,
                  icon: Icon(
                    item.completed
                        ? Icons.check_box
                        : Icons.check_box_outline_blank,
                  ),
                  label: Text(item.completed ? 'Done' : 'Mark as done'),
                ),
                OutlinedButton.icon(
                  onPressed: () async {
                    await Navigator.of(context).push(
                      MaterialPageRoute<void>(
                        builder: (_) => NoteEditorPage(
                          database: database,
                          itemId: itemId,
                          itemName: item.name,
                        ),
                      ),
                    );
                  },
                  icon: const Icon(Icons.edit_note),
                  label: Text(note == null ? 'Add note' : 'Edit note'),
                ),
                if (note != null)
                  OutlinedButton.icon(
                    onPressed: () => Navigator.of(context).push(
                      MaterialPageRoute<void>(
                        builder: (_) =>
                            ReaderPage(database: database, itemId: item.id),
                      ),
                    ),
                    icon: const Icon(Icons.menu_book),
                    label: const Text('Read full screen'),
                  ),
              ],
            ),
            const Divider(height: 32),
            if (note == null)
              const Text(
                'No note yet. Add one to keep your study material with this topic.',
              )
            else
              _NoteContent(
                database: database,
                planId: item.planId,
                content: note['content'] as String,
                format: note['format'] as String,
              ),
            if (item.isLeaf && item.type == 'TOPIC')
              ConfidenceCard(
                database: database,
                itemId: item.id,
                level: confidence,
              ),
            TimeCard(
              database: database,
              itemId: item.id,
              itemName: item.name,
              minutes: minutes,
            ),
            TagsCard(
              database: database,
              itemId: item.id,
              tags: tags,
              knownTags: allTags,
            ),
            LinksCard(database: database, itemId: item.id, links: links),
            if (backlinks.isNotEmpty) ...[
              const ListTile(title: Text('Linked from')),
              for (final backlink in backlinks)
                ListTile(
                  leading: const Icon(Icons.link),
                  title: Text(backlink['name'] as String),
                  onTap: () => Navigator.of(context).push(
                    MaterialPageRoute<void>(
                      builder: (_) => TopicPage(
                        database: database,
                        itemId: backlink['id'] as int,
                      ),
                    ),
                  ),
                ),
            ],
          ],
        ),
      );
    },
  );
}

class ReaderPage extends StatefulWidget {
  const ReaderPage({required this.database, required this.itemId, super.key});

  final AppDatabase database;
  final int itemId;

  @override
  State<ReaderPage> createState() => _ReaderPageState();
}

class _ReaderPageState extends State<ReaderPage> {
  bool _showChrome = true;
  double _scrollProgress = 0;
  String? _readingFontOverride;
  double? _textScaleOverride;
  String? _readingThemeOverride;

  @override
  void initState() {
    super.initState();
    unawaited(widget.database.rememberReading(widget.itemId));
  }

  @override
  void didUpdateWidget(covariant ReaderPage oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.itemId != widget.itemId) {
      _scrollProgress = 0;
      unawaited(widget.database.rememberReading(widget.itemId));
    }
  }

  Future<void> _setTextScale(double scale) async {
    final previous = _textScaleOverride;
    setState(() => _textScaleOverride = scale);
    try {
      await widget.database.setMeta('pref_text_scale', '$scale');
    } catch (error) {
      if (mounted) {
        setState(() => _textScaleOverride = previous);
        _showError(context, error);
      }
    }
  }

  Future<void> _setReadingTheme(String theme) async {
    final previous = _readingThemeOverride;
    setState(() => _readingThemeOverride = theme);
    try {
      await widget.database.setMeta('pref_reading_theme', theme);
    } catch (error) {
      if (mounted) {
        setState(() => _readingThemeOverride = previous);
        _showError(context, error);
      }
    }
  }

  Future<void> _setReadingFont(String font) async {
    final previous = _readingFontOverride;
    setState(() => _readingFontOverride = font);
    try {
      await widget.database.setMeta('pref_reading_font', font);
    } catch (error) {
      if (mounted) {
        setState(() => _readingFontOverride = previous);
        _showError(context, error);
      }
    }
  }

  Future<void> _markRead(int itemId) async {
    try {
      await widget.database.markRead(itemId);
    } catch (error) {
      if (mounted) _showError(context, error);
    }
  }

  Future<void> _toggleDone(LearningItem item) async {
    try {
      await widget.database.setCompleted(item.id, !item.completed);
    } catch (error) {
      if (mounted) _showError(context, error);
    }
  }

  void _updateScrollProgress(ScrollMetrics metrics) {
    final progress = metrics.maxScrollExtent <= 0
        ? 0.0
        : (metrics.pixels / metrics.maxScrollExtent).clamp(0.0, 1.0).toDouble();
    if ((progress - _scrollProgress).abs() >= 0.01) {
      setState(() => _scrollProgress = progress);
    }
  }

  @override
  Widget build(BuildContext context) => _AsyncView<List<Object?>>(
    database: widget.database,
    loadKey: widget.itemId,
    load: () async {
      final item = await widget.database.item(widget.itemId);
      final plan = item == null
          ? null
          : await widget.database.plan(item.planId);
      return [
        item,
        await widget.database.note(widget.itemId),
        await widget.database.isRead(widget.itemId),
        await widget.database.readingNavigation(widget.itemId),
        await widget.database.meta('pref_reading_font') ?? 'serif',
        double.tryParse(await widget.database.meta('pref_text_scale') ?? '1') ??
            1.0,
        await widget.database.meta('pref_reading_theme') ?? 'auto',
        double.tryParse(
              await widget.database.meta('pref_line_height') ?? '1.7',
            ) ??
            1.7,
        await widget.database.itemPath(widget.itemId),
        plan?.name ?? '',
      ];
    },
    builder: (context, values) {
      final item = values[0] as LearningItem?;
      final note = values[1] as Map<String, Object?>?;
      final isRead = values[2] as bool;
      final nav = values[3] as Map<String, Object?>?;
      final font = _readingFontOverride ?? values[4] as String;
      final scale = _textScaleOverride ?? values[5] as double;
      final readingTheme = _readingThemeOverride ?? values[6] as String;
      final lineHeight = values[7] as double;
      final path = values[8] as String;
      final planName = values[9] as String;
      if (item == null || note == null) {
        return const Scaffold(
          body: _EmptyState(
            icon: Icons.menu_book_outlined,
            title: 'No note to read',
            message: 'Write a note for this topic first.',
          ),
        );
      }

      final effectiveTheme = readingTheme == 'auto'
          ? (Theme.of(context).brightness == Brightness.dark
                ? 'night'
                : 'paper')
          : readingTheme;
      final dark = effectiveTheme == 'night';
      final sepia = effectiveTheme == 'sepia';
      final background = dark
          ? const Color(0xff15181b)
          : sepia
          ? const Color(0xfff6ecd9)
          : Theme.of(context).colorScheme.surface;
      final foreground = dark
          ? const Color(0xffe6e9eb)
          : sepia
          ? const Color(0xff433422)
          : Theme.of(context).colorScheme.onSurface;
      final muted = foreground.withAlpha(175);
      final accent = sepia
          ? const Color(0xffa8742a)
          : Theme.of(context).colorScheme.primary;
      final noteCount = nav?['count'] as int? ?? 0;
      final noteIndex = nav?['index'] as int? ?? 0;
      final noteContent = note['content'] as String? ?? '';
      final checkable = item.isTopic && item.isLeaf;
      final family = switch (font) {
        'mono' => 'monospace',
        'sans' => 'sans-serif',
        _ => 'serif',
      };
      final themeIcon = dark
          ? Icons.dark_mode_outlined
          : sepia
          ? Icons.coffee_outlined
          : Icons.wb_sunny_outlined;
      final breadcrumb = [
        if (planName.isNotEmpty) planName,
        if (path.isNotEmpty) path,
      ].join(' › ');

      return Scaffold(
        backgroundColor: background,
        body: SafeArea(
          child: Column(
            children: [
              LinearProgressIndicator(
                value: _scrollProgress,
                minHeight: 2,
                color: accent,
                backgroundColor: foreground.withAlpha(24),
              ),
              if (_showChrome)
                Padding(
                  padding: const EdgeInsets.fromLTRB(4, 4, 8, 4),
                  child: Row(
                    children: [
                      IconButton(
                        tooltip: 'Back',
                        onPressed: () => Navigator.of(context).maybePop(),
                        icon: const Icon(Icons.arrow_back),
                      ),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            if (breadcrumb.isNotEmpty)
                              Text(
                                breadcrumb,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: Theme.of(context).textTheme.labelSmall
                                    ?.copyWith(color: muted),
                              ),
                            Text(
                              item.name,
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: Theme.of(context).textTheme.titleMedium
                                  ?.copyWith(
                                    color: foreground,
                                    fontWeight: FontWeight.w700,
                                  ),
                            ),
                          ],
                        ),
                      ),
                      IconButton(
                        tooltip: 'Smaller text',
                        onPressed: scale <= 0.8
                            ? null
                            : () => _setTextScale(
                                (scale - 0.1).clamp(0.8, 1.6).toDouble(),
                              ),
                        icon: const Icon(Icons.text_decrease),
                      ),
                      IconButton(
                        tooltip: 'Larger text',
                        onPressed: scale >= 1.6
                            ? null
                            : () => _setTextScale(
                                (scale + 0.1).clamp(0.8, 1.6).toDouble(),
                              ),
                        icon: const Icon(Icons.text_increase),
                      ),
                      PopupMenuButton<String>(
                        tooltip: 'Reading background',
                        initialValue: readingTheme,
                        onSelected: _setReadingTheme,
                        itemBuilder: (_) => [
                          PopupMenuItem(
                            value: 'auto',
                            child: Row(
                              children: [
                                const Expanded(child: Text('Automatic')),
                                if (readingTheme == 'auto')
                                  Icon(Icons.check, color: accent, size: 18),
                              ],
                            ),
                          ),
                          PopupMenuItem(
                            value: 'paper',
                            child: Row(
                              children: [
                                const Expanded(child: Text('Paper')),
                                if (readingTheme == 'paper')
                                  Icon(Icons.check, color: accent, size: 18),
                              ],
                            ),
                          ),
                          PopupMenuItem(
                            value: 'sepia',
                            child: Row(
                              children: [
                                const Expanded(child: Text('Sepia')),
                                if (readingTheme == 'sepia')
                                  Icon(Icons.check, color: accent, size: 18),
                              ],
                            ),
                          ),
                          PopupMenuItem(
                            value: 'night',
                            child: Row(
                              children: [
                                const Expanded(child: Text('Night')),
                                if (readingTheme == 'night')
                                  Icon(Icons.check, color: accent, size: 18),
                              ],
                            ),
                          ),
                        ],
                        icon: Icon(themeIcon),
                      ),
                      PopupMenuButton<String>(
                        tooltip: 'Reading font',
                        initialValue: font,
                        onSelected: _setReadingFont,
                        itemBuilder: (_) => [
                          PopupMenuItem(
                            value: 'serif',
                            child: Row(
                              children: [
                                const Expanded(child: Text('Serif')),
                                if (font == 'serif')
                                  Icon(Icons.check, color: accent, size: 18),
                              ],
                            ),
                          ),
                          PopupMenuItem(
                            value: 'sans',
                            child: Row(
                              children: [
                                const Expanded(child: Text('Sans serif')),
                                if (font == 'sans')
                                  Icon(Icons.check, color: accent, size: 18),
                              ],
                            ),
                          ),
                          PopupMenuItem(
                            value: 'mono',
                            child: Row(
                              children: [
                                const Expanded(child: Text('Monospace')),
                                if (font == 'mono')
                                  Icon(Icons.check, color: accent, size: 18),
                              ],
                            ),
                          ),
                        ],
                        icon: const Icon(Icons.font_download_outlined),
                      ),
                    ],
                  ),
                ),
              Expanded(
                child: Theme(
                  data: Theme.of(context).copyWith(
                    textTheme: Theme.of(context).textTheme.apply(
                      fontFamily: family,
                      bodyColor: foreground,
                      displayColor: foreground,
                    ),
                  ),
                  child: MediaQuery(
                    data: MediaQuery.of(context)
                        .copyWith(textScaler: TextScaler.linear(scale)),
                    child: NotificationListener<ScrollNotification>(
                      onNotification: (notification) {
                        _updateScrollProgress(notification.metrics);
                        return false;
                      },
                      child: GestureDetector(
                        behavior: HitTestBehavior.translucent,
                        onTap: () => setState(() => _showChrome = !_showChrome),
                        child: ListView(
                          padding: const EdgeInsets.fromLTRB(22, 18, 22, 28),
                          children: [
                            _NoteContent(
                              database: widget.database,
                              planId: item.planId,
                              content: noteContent,
                              format: note['format'] as String,
                              lineHeight: lineHeight,
                              openWikiInReader: true,
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                ),
              ),
              if (_showChrome)
                Container(
                  padding: const EdgeInsets.fromLTRB(10, 4, 10, 8),
                  decoration: BoxDecoration(
                    border: Border(
                      top: BorderSide(color: foreground.withAlpha(24)),
                    ),
                  ),
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Row(
                        children: [
                          IconButton(
                            tooltip: 'Previous note',
                            onPressed: nav?['previousId'] == null
                                ? null
                                : () => Navigator.of(context).pushReplacement(
                                    MaterialPageRoute<void>(
                                      builder: (_) => ReaderPage(
                                        database: widget.database,
                                        itemId: nav!['previousId'] as int,
                                      ),
                                    ),
                                  ),
                            icon: const Icon(Icons.chevron_left),
                          ),
                          Expanded(
                            child: Text(
                              noteCount == 0 ? '' : '$noteIndex / $noteCount',
                              textAlign: TextAlign.center,
                              style: Theme.of(context).textTheme.labelMedium
                                  ?.copyWith(color: muted),
                            ),
                          ),
                          IconButton(
                            tooltip: 'Next note',
                            onPressed: nav?['nextId'] == null
                                ? null
                                : () => Navigator.of(context).pushReplacement(
                                    MaterialPageRoute<void>(
                                      builder: (_) => ReaderPage(
                                        database: widget.database,
                                        itemId: nav!['nextId'] as int,
                                      ),
                                    ),
                                  ),
                            icon: const Icon(Icons.chevron_right),
                          ),
                        ],
                      ),
                      if (noteContent.trim().isNotEmpty || checkable)
                        Row(
                          children: [
                            if (noteContent.trim().isNotEmpty)
                              Expanded(
                                child: OutlinedButton.icon(
                                  onPressed: isRead
                                      ? null
                                      : () => _markRead(item.id),
                                  style: OutlinedButton.styleFrom(
                                    foregroundColor: accent,
                                    disabledForegroundColor: accent.withAlpha(
                                      170,
                                    ),
                                    side: BorderSide(color: accent),
                                    shape: const StadiumBorder(),
                                    minimumSize: const Size(0, 44),
                                  ),
                                  icon: Icon(
                                    isRead
                                        ? Icons.check_circle
                                        : Icons.menu_book_outlined,
                                  ),
                                  label: Text(
                                    isRead ? 'Read' : 'Mark as read',
                                    maxLines: 1,
                                  ),
                                ),
                              ),
                            if (noteContent.trim().isNotEmpty && checkable)
                              const SizedBox(width: 8),
                            if (checkable)
                              Expanded(
                                child: FilledButton.icon(
                                  onPressed: () => _toggleDone(item),
                                  style: FilledButton.styleFrom(
                                    backgroundColor: item.completed
                                        ? Colors.transparent
                                        : accent,
                                    foregroundColor: item.completed
                                        ? accent
                                        : background,
                                    side: BorderSide(color: accent),
                                    shape: const StadiumBorder(),
                                    minimumSize: const Size(0, 44),
                                  ),
                                  icon: Icon(
                                    item.completed
                                        ? Icons.check_circle
                                        : Icons.check_circle_outline,
                                  ),
                                  label: Text(
                                    item.completed ? 'Done' : 'Mark as done',
                                    maxLines: 1,
                                  ),
                                ),
                              ),
                          ],
                        ),
                    ],
                  ),
                ),
            ],
          ),
        ),
      );
    },
  );
}

class NoteEditorPage extends StatefulWidget {
  const NoteEditorPage({
    required this.database,
    required this.itemId,
    required this.itemName,
    super.key,
  });
  final AppDatabase database;
  final int itemId;
  final String itemName;

  @override
  State<NoteEditorPage> createState() => _NoteEditorPageState();
}

class _NoteEditorPageState extends State<NoteEditorPage> {
  final _controller = TextEditingController();
  String _format = 'MARKDOWN';
  bool _initialized = false;
  bool _saving = false;

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  Future<void> _save() async {
    setState(() => _saving = true);
    try {
      await widget.database.saveNote(widget.itemId, _controller.text, _format);
      if (mounted) Navigator.pop(context);
    } catch (error) {
      if (mounted) _showError(context, error);
    } finally {
      if (mounted) setState(() => _saving = false);
    }
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(
      title: Text(
        'Note: ${widget.itemName}',
        maxLines: 1,
        overflow: TextOverflow.ellipsis,
      ),
      actions: [
        TextButton(
          onPressed: _saving ? null : _save,
          child: Text(_saving ? 'Saving…' : 'Save'),
        ),
      ],
    ),
    body: FutureBuilder<Map<String, Object?>?>(
      future: widget.database.note(widget.itemId),
      builder: (context, snapshot) {
        if (snapshot.hasError) {
          return _ErrorPanel(error: snapshot.error);
        }
        if (!snapshot.hasData) {
          return const Center(child: CircularProgressIndicator());
        }
        if (!_initialized) {
          final note = snapshot.data;
          if (note != null) {
            _controller.text = note['content'] as String;
            _format = note['format'] as String;
          }
          _initialized = true;
        }
        return Padding(
          padding: const EdgeInsets.all(12),
          child: Column(
            children: [
              DropdownButtonFormField<String>(
                initialValue: _format,
                decoration: const InputDecoration(labelText: 'Format'),
                items: const [
                  DropdownMenuItem(value: 'MARKDOWN', child: Text('Markdown')),
                  DropdownMenuItem(value: 'HTML', child: Text('HTML')),
                ],
                onChanged: (value) =>
                    setState(() => _format = value ?? 'MARKDOWN'),
              ),
              const SizedBox(height: 8),
              Expanded(
                child: TextField(
                  controller: _controller,
                  expands: true,
                  maxLines: null,
                  minLines: null,
                  textAlignVertical: TextAlignVertical.top,
                  decoration: const InputDecoration(
                    border: OutlineInputBorder(),
                    hintText: 'Write explanations, examples, formulas, and study notes…',
                  ),
                ),
              ),
            ],
          ),
        );
      },
    ),
  );
}

class _NoteContent extends StatelessWidget {
  const _NoteContent({
    required this.database,
    required this.planId,
    required this.content,
    required this.format,
    this.lineHeight = 1.7,
    this.openWikiInReader = false,
  });
  final AppDatabase database;
  final int planId;
  final String content;
  final String format;
  final double lineHeight;
  final bool openWikiInReader;

  @override
  Widget build(BuildContext context) {
    final source = format == 'HTML' ? _htmlToMarkdown(content) : content;
    final markdown = source.replaceAllMapped(
      RegExp(r'\[\[([^\[\]\n|]{1,200})(?:\|([^\[\]\n]{0,200}))?\]\]'),
      (match) {
        final target = match.group(1)!.trim();
        final label = match.group(2)?.trim().isNotEmpty == true
            ? match.group(2)!.trim()
            : target;
        return '[$label](wiki:${Uri.encodeComponent(target)})';
      },
    );
    return MarkdownBody(
      data: markdown,
      selectable: true,
      styleSheet: MarkdownStyleSheet(
        p: Theme.of(context).textTheme.bodyLarge
            ?.copyWith(height: lineHeight, fontWeight: FontWeight.w500),
        h1: Theme.of(context).textTheme.headlineSmall
            ?.copyWith(fontWeight: FontWeight.w800, height: 1.2),
        h2: Theme.of(context).textTheme.titleLarge
            ?.copyWith(fontWeight: FontWeight.w800, height: 1.25),
        h3: Theme.of(context).textTheme.titleMedium
            ?.copyWith(fontWeight: FontWeight.w800, height: 1.3),
      ),
      onTapLink: (text, href, title) {
        if (href != null) unawaited(_openLink(context, href));
      },
    );
  }

  Future<void> _openLink(BuildContext context, String href) async {
    try {
      if (href.startsWith('wiki:')) {
        final target = Uri.decodeComponent(href.substring(5));
        final itemId = await database.resolveWikiLink(planId, target);
        if (itemId == null) {
          throw StateError('No topic named “$target” exists in this plan.');
        }
        if (context.mounted) {
          await Navigator.of(context).push(
            MaterialPageRoute<void>(
              builder: (_) => openWikiInReader
                  ? ReaderPage(database: database, itemId: itemId)
                  : TopicPage(database: database, itemId: itemId),
            ),
          );
        }
      } else {
        final uri = Uri.parse(href);
        if (!await launchUrl(uri, mode: LaunchMode.externalApplication)) {
          throw StateError('No app could open this link.');
        }
      }
    } catch (error) {
      if (context.mounted) _showError(context, error);
    }
  }
}

String _htmlToMarkdown(String content) {
  var markdown = content
      .replaceAllMapped(
        RegExp(
          "<a\\b[^>]*href=['\"]([^'\"]+)['\"][^>]*>([\\s\\S]*?)</a>",
          caseSensitive: false,
        ),
        (match) =>
            '[${html_parser.parseFragment(match.group(2)!).text ?? ''}](${match.group(1)})',
      )
      .replaceAllMapped(
        RegExp(r'<h([1-6])\b[^>]*>', caseSensitive: false),
        (match) => '${List.filled(int.parse(match.group(1)!), '#').join()} ',
      )
      .replaceAll(RegExp(r'</h[1-6]\s*>', caseSensitive: false), '\n\n')
      .replaceAll(RegExp(r'<br\s*/?>', caseSensitive: false), '\n')
      .replaceAll(RegExp(r'<li\b[^>]*>', caseSensitive: false), '\n- ')
      .replaceAll(
        RegExp(r'</(?:p|div|li|ul|ol|blockquote)\s*>', caseSensitive: false),
        '\n\n',
      )
      .replaceAll(RegExp(r'<(?:strong|b)\b[^>]*>', caseSensitive: false), '**')
      .replaceAll(RegExp(r'</(?:strong|b)\s*>', caseSensitive: false), '**')
      .replaceAll(RegExp(r'<(?:em|i)\b[^>]*>', caseSensitive: false), '*')
      .replaceAll(RegExp(r'</(?:em|i)\s*>', caseSensitive: false), '*')
      .replaceAll(RegExp(r'<code\b[^>]*>', caseSensitive: false), '`')
      .replaceAll(RegExp(r'</code\s*>', caseSensitive: false), '`')
      .replaceAll(RegExp(r'<[^>]*>'), '');
  markdown = html_parser.parseFragment(markdown).text ?? '';
  return markdown.trim();
}

class ShortReadPage extends StatefulWidget {
  const ShortReadPage({required this.database, super.key});
  final AppDatabase database;

  @override
  State<ShortReadPage> createState() => _ShortReadPageState();
}

class _ShortReadPageState extends State<ShortReadPage> {
  int _budget = 15;
  int _shuffleSeed = 0;
  int? _previousFirstId;

  AppDatabase get database => widget.database;

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Short Read')),
    body: _AsyncView<List<Map<String, Object?>>>(
      database: database,
      load: database.unreadNotes,
      builder: (context, items) {
        if (items.isEmpty) {
          return const _EmptyState(
            icon: Icons.done_all,
            title: 'All caught up',
            message: 'New or updated notes will appear here.',
          );
        }
        final candidates = items.map(ShortReadCandidate.fromRow).toList();
        final recommendations = recommendRandomShortReads(
          candidates,
          _budget,
          previousFirstId: _previousFirstId,
          random: math.Random(_shuffleSeed),
        );
        return Column(
          children: [
            Padding(
              padding: const EdgeInsets.fromLTRB(18, 8, 18, 8),
              child: Container(
                padding: const EdgeInsets.all(18),
                decoration: BoxDecoration(
                  color: Theme.of(context).colorScheme.primaryContainer,
                  borderRadius: BorderRadius.circular(20),
                ),
                child: Row(
                  children: [
                    Container(
                      width: 48,
                      height: 48,
                      decoration: BoxDecoration(
                        color: Theme.of(context).colorScheme.surface,
                        borderRadius: BorderRadius.circular(16),
                      ),
                      child: Icon(
                        Icons.auto_stories_rounded,
                        color: Theme.of(context).colorScheme.primary,
                      ),
                    ),
                    const SizedBox(width: 14),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            'Read with the time you have',
                            style: Theme.of(context).textTheme.titleSmall
                                ?.copyWith(fontWeight: FontWeight.w800),
                          ),
                          const SizedBox(height: 3),
                          Text(
                            'A steady set of unread notes sized to your time.',
                            style: Theme.of(context).textTheme.bodySmall,
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ),
            Card(
              margin: const EdgeInsets.fromLTRB(18, 4, 18, 10),
              child: Padding(
                padding: const EdgeInsets.fromLTRB(16, 12, 16, 10),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        const Icon(Icons.schedule_rounded),
                        const SizedBox(width: 8),
                        Expanded(
                          child: Text(
                            'Time available',
                            style: Theme.of(context).textTheme.titleSmall
                                ?.copyWith(fontWeight: FontWeight.w800),
                          ),
                        ),
                        Text(
                          '$_budget min',
                          style: Theme.of(context).textTheme.titleSmall
                              ?.copyWith(
                                color: Theme.of(context).colorScheme.primary,
                                fontWeight: FontWeight.w800,
                              ),
                        ),
                      ],
                    ),
                    Slider(
                      value: _budget.toDouble(),
                      min: 5,
                      max: 30,
                      divisions: 5,
                      label: '$_budget min',
                      onChanged: (value) => setState(() {
                        _budget = value.round();
                      }),
                    ),
                    Align(
                      alignment: Alignment.centerRight,
                      child: FilledButton.tonalIcon(
                        onPressed: () => setState(() {
                          if (recommendations.isNotEmpty) {
                            _previousFirstId = recommendations.first.itemId;
                          }
                          _shuffleSeed++;
                        }),
                        icon: const Icon(Icons.shuffle_rounded),
                        label: const Text('Refresh picks'),
                      ),
                    ),
                  ],
                ),
              ),
            ),
            if (recommendations.isEmpty)
              Expanded(
                child: _EmptyState(
                  icon: Icons.timer_off_outlined,
                  title: 'No short notes available',
                  message: 'No unread note fits within $_budget minutes.',
                ),
              )
            else
              Expanded(
                child: ListView(
                  padding: const EdgeInsets.fromLTRB(18, 0, 18, 16),
                  children: [
                    _SectionHeading(
                      title: 'Picked for you',
                      trailing: '${recommendations.length}',
                    ),
                    Padding(
                      padding: const EdgeInsets.only(top: 2, bottom: 8),
                      child: Text(
                        '${recommendations.fold<int>(0, (total, item) => total + item.minutes)} of $_budget minutes planned',
                        style: Theme.of(context).textTheme.bodySmall,
                      ),
                    ),
                    for (final item in recommendations)
                      _ShortReadTile(
                        item: item,
                        onTap: () => Navigator.of(context).push(
                          MaterialPageRoute<void>(
                            builder: (_) => ReaderPage(
                              database: database,
                              itemId: item.itemId,
                            ),
                          ),
                        ),
                      ),
                  ],
                ),
              ),
          ],
        );
      },
    ),
  );
}

class _ShortReadTile extends StatelessWidget {
  const _ShortReadTile({required this.item, required this.onTap});

  final ShortReadCandidate item;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) => Card(
    child: InkWell(
      borderRadius: BorderRadius.circular(20),
      onTap: onTap,
      child: Padding(
        padding: const EdgeInsets.all(15),
        child: Row(
          children: [
            Container(
              width: 44,
              height: 44,
              decoration: BoxDecoration(
                color: Theme.of(context).colorScheme.primaryContainer,
                borderRadius: BorderRadius.circular(15),
              ),
              child: Icon(
                Icons.menu_book_rounded,
                color: Theme.of(context).colorScheme.primary,
              ),
            ),
            const SizedBox(width: 13),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    item.name,
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: Theme.of(context).textTheme.titleSmall
                        ?.copyWith(fontWeight: FontWeight.w800),
                  ),
                  const SizedBox(height: 4),
                  Text(
                    '${item.planName}${item.parentName == null ? '' : ' · ${item.parentName}'}',
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: Theme.of(context).textTheme.bodySmall,
                  ),
                  const SizedBox(height: 5),
                  Text(
                    '${item.minutes} min · ${item.wordCount} words',
                    style: Theme.of(context).textTheme.labelSmall?.copyWith(
                      color: Theme.of(context).colorScheme.primary,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(width: 8),
            Icon(
              Icons.arrow_forward_rounded,
              color: Theme.of(context).colorScheme.onSurfaceVariant,
            ),
          ],
        ),
      ),
    ),
  );
}

class SearchPage extends StatefulWidget {
  const SearchPage({required this.database, super.key});
  final AppDatabase database;

  @override
  State<SearchPage> createState() => _SearchPageState();
}

class _SearchPageState extends State<SearchPage> {
  String _query = '';

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Search')),
    body: Column(
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 8, 16, 8),
          child: TextField(
            decoration: const InputDecoration(
              hintText: 'Search plans, topics, and notes',
              prefixIcon: Icon(Icons.search),
              border: OutlineInputBorder(),
            ),
            onChanged: (value) => setState(() => _query = value),
          ),
        ),
        Expanded(
          child: _query.trim().isEmpty
              ? const Center(child: Text('Enter a search term.'))
              : _AsyncView<List<Map<String, Object?>>>(
                  database: widget.database,
                  loadKey: _query,
                  load: () => widget.database.search(_query),
                  builder: (context, results) => results.isEmpty
                      ? const _EmptyState(
                          icon: Icons.search_off,
                          title: 'No results',
                          message: 'Try another word or phrase.',
                        )
                      : ListView.builder(
                          itemCount: results.length,
                          itemBuilder: (context, index) {
                            final result = results[index];
                            return ListTile(
                              title: Text(result['name'] as String),
                              subtitle: Text(result['plan_name'] as String),
                              onTap: () => Navigator.of(context).push(
                                MaterialPageRoute<void>(
                                  builder: (_) => TopicPage(
                                    database: widget.database,
                                    itemId: result['id'] as int,
                                  ),
                                ),
                              ),
                            );
                          },
                        ),
                ),
        ),
      ],
    ),
  );
}

class FlashcardsPage extends StatefulWidget {
  const FlashcardsPage({required this.database, super.key});
  final AppDatabase database;

  @override
  State<FlashcardsPage> createState() => _FlashcardsPageState();
}

class _FlashcardsPageState extends State<FlashcardsPage> {
  int _index = 0;
  bool _showAnswer = false;

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Flashcards')),
    body: _AsyncView<List<Map<String, Object?>>>(
      database: widget.database,
      load: widget.database.dueCards,
      builder: (context, cards) {
        if (cards.isEmpty) {
          return const _EmptyState(
            icon: Icons.celebration_outlined,
            title: 'No cards due',
            message: 'Add Q: and A: pairs to a note to create flashcards.',
          );
        }
        final index = _index % cards.length;
        final card = cards[index];
        return Padding(
          padding: const EdgeInsets.all(20),
          child: Column(
            children: [
              Text(
                '${index + 1} of ${cards.length} · ${card['item_name']}',
                style: Theme.of(context).textTheme.titleSmall,
              ),
              Align(
                alignment: Alignment.centerRight,
                child: PopupMenuButton<String>(
                  tooltip: 'Card options',
                  onSelected: (value) {
                    if (value == 'retire') _retireCard(card);
                  },
                  itemBuilder: (_) => const [
                    PopupMenuItem(
                      value: 'retire',
                      child: Text('Retire this flashcard'),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 18),
              Expanded(
                child: Card(
                  child: InkWell(
                    borderRadius: BorderRadius.circular(12),
                    onTap: () => setState(() => _showAnswer = !_showAnswer),
                    child: Center(
                      child: SingleChildScrollView(
                        padding: const EdgeInsets.all(24),
                        child: _showAnswer
                            ? MarkdownBody(
                                data: card['answer'] as String,
                                selectable: true,
                                styleSheet: MarkdownStyleSheet(
                                  p: Theme.of(context).textTheme.headlineSmall,
                                ),
                              )
                            : Text(
                                card['question'] as String,
                                textAlign: TextAlign.center,
                                style: Theme.of(context)
                                    .textTheme
                                    .headlineSmall,
                              ),
                      ),
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 8),
              if (!_showAnswer)
                FilledButton(
                  onPressed: () => setState(() => _showAnswer = true),
                  child: const Text('Show answer'),
                )
              else
                Row(
                  children: [
                    Expanded(
                      child: OutlinedButton.icon(
                        onPressed: () => _review(card, false),
                        icon: const Icon(Icons.refresh),
                        label: const Text('Forgot'),
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: FilledButton.icon(
                        onPressed: () => _review(card, true),
                        icon: const Icon(Icons.check),
                        label: const Text('Remembered'),
                      ),
                    ),
                  ],
                ),
            ],
          ),
        );
      },
    ),
  );

  Future<void> _review(Map<String, Object?> card, bool remembered) async {
    try {
      await widget.database.reviewCard(card['id'] as int, remembered);
      if (mounted) {
        setState(() {
          _index = 0;
          _showAnswer = false;
        });
      }
    } catch (error) {
      if (mounted) _showError(context, error);
    }
  }

  Future<void> _retireCard(Map<String, Object?> card) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Retire this flashcard?'),
        content: const Text(
          'It will stop appearing in reviews. The question and answer remain in the note.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(context, true),
            child: const Text('Retire'),
          ),
        ],
      ),
    );
    if (confirmed != true) return;
    try {
      await widget.database.retireCard(card['id'] as int);
      if (mounted) {
        setState(() {
          _index = 0;
          _showAnswer = false;
        });
      }
    } catch (error) {
      if (mounted) _showError(context, error);
    }
  }
}

class ProfilePage extends StatelessWidget {
  const ProfilePage({
    required this.database,
    required this.themeMode,
    required this.accentName,
    super.key,
  });
  final AppDatabase database;
  final ValueNotifier<ThemeMode> themeMode;
  final ValueNotifier<String> accentName;

  @override
  Widget build(BuildContext context) => Scaffold(
    body: SafeArea(
      child: _AsyncView<List<Object?>>(
        database: database,
        load: () async {
          final goal =
              int.tryParse(await database.meta('pref_daily_goal') ?? '') ?? 10;
          final stats = await loadLearningStats(database.db, goal: goal);
          final paired =
              (await database.meta('sync_token'))?.isNotEmpty ?? false;
          return [stats, paired];
        },
        builder: (context, values) {
          final stats = values[0] as LearningStats;
          final paired = values[1] as bool;
          final theme = Theme.of(context);
          final scheme = theme.colorScheme;
          final metrics = [
            (
              Icons.check_circle_outline,
              '${stats.totals.topicsDone}',
              'Topics done',
            ),
            (Icons.edit_note, '${stats.totals.notes}', 'Notes'),
            (
              Icons.local_fire_department_outlined,
              '${stats.totals.bestStreak}',
              'Best streak',
            ),
            (Icons.style_outlined, '${stats.totals.cardStages}', 'Card stages'),
            (Icons.autorenew, '${stats.totals.reviewStages}', 'Reviews passed'),
            (
              Icons.workspace_premium_outlined,
              '${stats.totals.plansFinished}',
              'Plans finished',
            ),
          ];
          final earned = stats.badges.where((badge) => badge.earned).length;

          return ListView(
            padding: const EdgeInsets.fromLTRB(18, 18, 18, 28),
            children: [
              Text(
                'Profile',
                style: theme.textTheme.headlineMedium?.copyWith(
                  fontWeight: FontWeight.w800,
                ),
              ),
              const SizedBox(height: 18),
              Container(
                padding: const EdgeInsets.all(18),
                decoration: BoxDecoration(
                  color: scheme.surface,
                  borderRadius: BorderRadius.circular(22),
                  border: Border.all(color: scheme.outlineVariant),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Container(
                          width: 76,
                          height: 76,
                          decoration: BoxDecoration(
                            color: scheme.primary,
                            shape: BoxShape.circle,
                          ),
                          alignment: Alignment.center,
                          child: Text(
                            '${stats.level.level}',
                            style: theme.textTheme.headlineMedium?.copyWith(
                              color: scheme.onPrimary,
                              fontWeight: FontWeight.w900,
                            ),
                          ),
                        ),
                        const SizedBox(width: 16),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                'LEVEL ${stats.level.level}',
                                style: theme.textTheme.labelSmall?.copyWith(
                                  color: scheme.onSurfaceVariant,
                                  fontWeight: FontWeight.w800,
                                  letterSpacing: 1,
                                ),
                              ),
                              Text(
                                stats.level.title,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: theme.textTheme.titleLarge?.copyWith(
                                  fontWeight: FontWeight.w800,
                                ),
                              ),
                              Text(
                                '${stats.totals.xp.toString()} XP · $earned/${stats.badges.length} badges',
                                style: theme.textTheme.bodySmall?.copyWith(
                                  color: scheme.onSurfaceVariant,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 18),
                    ClipRRect(
                      borderRadius: BorderRadius.circular(8),
                      child: LinearProgressIndicator(
                        value: stats.level.span == 0
                            ? 0
                            : (stats.level.into / stats.level.span)
                                  .clamp(0.0, 1.0)
                                  .toDouble(),
                        minHeight: 7,
                      ),
                    ),
                    const SizedBox(height: 7),
                    Align(
                      alignment: Alignment.centerRight,
                      child: Text(
                        '${stats.level.nextAt - stats.totals.xp} XP to level ${stats.level.level + 1}',
                        style: theme.textTheme.labelSmall?.copyWith(
                          color: scheme.onSurfaceVariant,
                        ),
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 16),
              LayoutBuilder(
                builder: (context, constraints) {
                  final width = (constraints.maxWidth - 16) / 3;
                  return Wrap(
                    spacing: 8,
                    runSpacing: 8,
                    children: [
                      for (final metric in metrics)
                        SizedBox(
                          width: width,
                          child: _ProfileMetric(
                            icon: metric.$1,
                            value: metric.$2,
                            label: metric.$3,
                          ),
                        ),
                    ],
                  );
                },
              ),
              const SizedBox(height: 22),
              Row(
                children: [
                  Text('Badges', style: theme.textTheme.titleLarge),
                  const Spacer(),
                  Text(
                    '$earned/${stats.badges.length} earned',
                    style: theme.textTheme.bodySmall?.copyWith(
                      color: scheme.onSurfaceVariant,
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 10),
              LayoutBuilder(
                builder: (context, constraints) {
                  final width = (constraints.maxWidth - 16) / 3;
                  return Wrap(
                    spacing: 8,
                    runSpacing: 8,
                    children: [
                      for (final badge in stats.badges)
                        SizedBox(
                          width: width,
                          child: _ProfileBadgeTile(badge: badge),
                        ),
                    ],
                  );
                },
              ),
              const SizedBox(height: 18),
              Container(
                decoration: BoxDecoration(
                  color: scheme.surface,
                  border: Border.all(color: scheme.outlineVariant),
                  borderRadius: BorderRadius.circular(18),
                ),
                child: Column(
                  children: [
                    _ProfileActionRow(
                      icon: Icons.settings_outlined,
                      title: 'Settings',
                      detail: 'Theme, reading font',
                      onTap: () => Navigator.of(context).push(
                        MaterialPageRoute<void>(
                          builder: (_) => SettingsPage(
                            themeMode: themeMode,
                            accentName: accentName,
                            database: database,
                          ),
                        ),
                      ),
                    ),
                    Divider(
                      height: 1,
                      indent: 64,
                      color: scheme.outlineVariant,
                    ),
                    _ProfileActionRow(
                      icon: Icons.sync,
                      title: 'Sync with computer',
                      detail: paired ? 'Paired' : 'Not paired',
                      onTap: () => Navigator.of(context).push(
                        MaterialPageRoute<void>(
                          builder: (_) => SyncPage(database: database),
                        ),
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 14),
              Text(
                'XP: 20 per topic completed, 15 per note, 10 per review passed, and 5 per flashcard stage.',
                textAlign: TextAlign.center,
                style: theme.textTheme.bodySmall?.copyWith(
                  color: scheme.onSurfaceVariant,
                ),
              ),
            ],
          );
        },
      ),
    ),
  );
}

IconData _badgeIcon(String name) => switch (name) {
  'footsteps' => Icons.directions_walk,
  'done_all' => Icons.done_all,
  'rocket_launch' => Icons.rocket_launch,
  'military_tech' => Icons.military_tech,
  'emoji_events' => Icons.emoji_events,
  'local_fire_department' => Icons.local_fire_department,
  'whatshot' => Icons.whatshot,
  'flare' => Icons.flare,
  'edit_note' => Icons.edit_note,
  'library_books' => Icons.library_books,
  'style' => Icons.style,
  'autorenew' => Icons.autorenew,
  _ => Icons.workspace_premium,
};

class _ProfileMetric extends StatelessWidget {
  const _ProfileMetric({
    required this.icon,
    required this.value,
    required this.label,
  });
  final IconData icon;
  final String value;
  final String label;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final scheme = theme.colorScheme;
    return Semantics(
      label: '$value $label',
      child: Container(
        padding: const EdgeInsets.all(11),
        decoration: BoxDecoration(
          color: scheme.surface,
          borderRadius: BorderRadius.circular(15),
          border: Border.all(color: scheme.outlineVariant),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Icon(icon, size: 18, color: scheme.primary),
            const SizedBox(height: 6),
            Text(
              value,
              maxLines: 1,
              style: theme.textTheme.titleLarge?.copyWith(
                fontWeight: FontWeight.w900,
              ),
            ),
            Text(
              label,
              maxLines: 2,
              overflow: TextOverflow.ellipsis,
              style: theme.textTheme.labelSmall?.copyWith(
                color: scheme.onSurfaceVariant,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _ProfileBadgeTile extends StatelessWidget {
  const _ProfileBadgeTile({required this.badge});

  final LearningBadge badge;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final scheme = theme.colorScheme;
    final earned = badge.earned;
    return Semantics(
      label:
          '${badge.title}: ${badge.description}. ${earned ? 'Earned' : '${(badge.progress * 100).round()} percent'}',
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 5, vertical: 12),
        decoration: BoxDecoration(
          color: earned ? scheme.primaryContainer : scheme.surfaceContainerLow,
          borderRadius: BorderRadius.circular(16),
        ),
        child: Column(
          children: [
            Container(
              width: 52,
              height: 52,
              decoration: BoxDecoration(
                color: earned ? scheme.primary : scheme.surfaceContainerHighest,
                shape: BoxShape.circle,
              ),
              alignment: Alignment.center,
              child: Icon(
                earned ? _badgeIcon(badge.icon) : Icons.lock_outline,
                size: 24,
                color: earned ? scheme.onPrimary : scheme.onSurfaceVariant,
              ),
            ),
            const SizedBox(height: 6),
            Text(
              badge.title,
              maxLines: 2,
              overflow: TextOverflow.ellipsis,
              textAlign: TextAlign.center,
              style: theme.textTheme.labelMedium?.copyWith(
                fontWeight: FontWeight.w700,
              ),
            ),
            if (!earned) ...[
              const SizedBox(height: 6),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 8),
                child: ClipRRect(
                  borderRadius: BorderRadius.circular(4),
                  child: LinearProgressIndicator(
                    value: badge.progress.clamp(0.0, 1.0).toDouble(),
                    minHeight: 4,
                  ),
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class _ProfileActionRow extends StatelessWidget {
  const _ProfileActionRow({
    required this.icon,
    required this.title,
    required this.detail,
    required this.onTap,
  });

  final IconData icon;
  final String title;
  final String detail;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final scheme = theme.colorScheme;
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(18),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
        child: Row(
          children: [
            Container(
              width: 38,
              height: 38,
              decoration: BoxDecoration(
                color: scheme.primaryContainer,
                borderRadius: BorderRadius.circular(13),
              ),
              alignment: Alignment.center,
              child: Icon(icon, size: 19, color: scheme.primary),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Text(
                title,
                style: theme.textTheme.bodyLarge?.copyWith(
                  fontWeight: FontWeight.w600,
                ),
              ),
            ),
            Text(
              detail,
              style: theme.textTheme.bodySmall?.copyWith(
                color: scheme.onSurfaceVariant,
              ),
            ),
            const SizedBox(width: 4),
            Icon(Icons.chevron_right, size: 20, color: scheme.onSurfaceVariant),
          ],
        ),
      ),
    );
  }
}

class SettingsPage extends StatefulWidget {
  const SettingsPage({
    required this.themeMode,
    required this.accentName,
    required this.database,
    super.key,
  });
  final ValueNotifier<ThemeMode> themeMode;
  final ValueNotifier<String> accentName;
  final AppDatabase database;

  @override
  State<SettingsPage> createState() => _SettingsPageState();
}

class _SettingsPageState extends State<SettingsPage> {
  AppDatabase get database => widget.database;
  final Map<String, String> _preferenceOverrides = {};

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Settings')),
    body: _AsyncView<Map<String, String>>(
      database: database,
      load: () async => {
        'daily_goal': await database.meta('pref_daily_goal') ?? '10',
        'reminder_enabled':
            await database.meta('pref_daily_reminder_enabled') ?? '0',
        'reminder_hour':
            await database.meta('pref_daily_reminder_hour') ?? '20',
        'reminder_minute':
            await database.meta('pref_daily_reminder_minute') ?? '0',
        'reading_font': await database.meta('pref_reading_font') ?? 'serif',
        'text_scale': await database.meta('pref_text_scale') ?? '1',
        'line_height': await database.meta('pref_line_height') ?? '1.7',
        'reading_theme': await database.meta('pref_reading_theme') ?? 'auto',
      },
      builder: (context, prefs) {
        final settings = {...prefs, ..._preferenceOverrides};
        final reminderTime = TimeOfDay(
          hour: (int.tryParse(settings['reminder_hour']!) ?? 20).clamp(0, 23),
          minute: (int.tryParse(settings['reminder_minute']!) ?? 0).clamp(
            0,
            59,
          ),
        );
        return ValueListenableBuilder<ThemeMode>(
          valueListenable: widget.themeMode,
          builder: (context, mode, _) => ValueListenableBuilder<String>(
            valueListenable: widget.accentName,
            builder: (context, accent, _) => ListView(
              padding: const EdgeInsets.all(16),
              children: [
                const ListTile(
                  title: Text('Appearance'),
                  subtitle: Text('Choose how the app looks on this device.'),
                ),
                RadioGroup<ThemeMode>(
                  groupValue: mode,
                  onChanged: (value) {
                    if (value != null) _setTheme(value);
                  },
                  child: Column(
                    children: const [
                      RadioListTile<ThemeMode>(
                        title: Text('System'),
                        value: ThemeMode.system,
                      ),
                      RadioListTile<ThemeMode>(
                        title: Text('Light'),
                        value: ThemeMode.light,
                      ),
                      RadioListTile<ThemeMode>(
                        title: Text('Dark'),
                        value: ThemeMode.dark,
                      ),
                    ],
                  ),
                ),
                const ListTile(title: Text('Accent colour')),
                Wrap(
                  spacing: 8,
                  children: [
                    for (final entry in const {
                      'teal': 'Teal',
                      'blue': 'Blue',
                      'green': 'Green',
                      'amber': 'Amber',
                      'violet': 'Violet',
                    }.entries)
                      ChoiceChip(
                        label: Text(entry.value),
                        selected: accent == entry.key,
                        onSelected: (_) => _setAccent(entry.key),
                      ),
                  ],
                ),
                const Divider(),
                const ListTile(title: Text('Reading')),
                _choiceRow(
                  context,
                  label: 'Font',
                  selected: settings['reading_font']!,
                  choices: const {
                    'sans': 'Sans',
                    'serif': 'Serif',
                    'mono': 'Mono',
                  },
                  onSelected: (value) =>
                      _setPreference('pref_reading_font', value),
                ),
                _choiceRow(
                  context,
                  label: 'Text size',
                  selected: settings['text_scale']!,
                  choices: const {
                    '0.85': 'A−',
                    '1': 'A',
                    '1.15': 'A+',
                    '1.3': 'A++',
                    '1.5': 'A+++',
                  },
                  onSelected: (value) =>
                      _setPreference('pref_text_scale', value),
                ),
                _choiceRow(
                  context,
                  label: 'Line spacing',
                  selected: settings['line_height']!,
                  choices: const {
                    '1.45': 'Compact',
                    '1.7': 'Comfortable',
                    '2': 'Airy',
                  },
                  onSelected: (value) =>
                      _setPreference('pref_line_height', value),
                ),
                _choiceRow(
                  context,
                  label: 'Reading background',
                  selected: settings['reading_theme']!,
                  choices: const {
                    'auto': 'Auto',
                    'paper': 'Paper',
                    'sepia': 'Sepia',
                    'night': 'Night',
                  },
                  onSelected: (value) =>
                      _setPreference('pref_reading_theme', value),
                ),
                const Divider(),
                const ListTile(title: Text('Daily goal')),
                _choiceRow(
                  context,
                  label: 'Learning actions per day',
                  selected: settings['daily_goal']!,
                  choices: const {'5': '5', '10': '10', '20': '20', '30': '30'},
                  onSelected: (value) =>
                      _setPreference('pref_daily_goal', value),
                ),
                const Padding(
                  padding: EdgeInsets.symmetric(horizontal: 16),
                  child: Text(
                    'A completed topic, review, or flashcard counts as one action.',
                  ),
                ),
                const Divider(),
                const ListTile(title: Text('Reading reminder')),
                SwitchListTile.adaptive(
                  title: const Text('Daily Short Read reminder'),
                  subtitle: Text(
                    'Suggest an unread note (15 minutes or less) at ${reminderTime.format(context)}. Pauses when none are available.',
                  ),
                  value: settings['reminder_enabled'] == '1',
                  onChanged: _setDailyReminderEnabled,
                ),
                ListTile(
                  leading: const Icon(Icons.schedule_outlined),
                  title: const Text('Reminder time'),
                  subtitle: const Text(
                    'Uses your local time; Android may deliver a little later.',
                  ),
                  trailing: Text(reminderTime.format(context)),
                  onTap: _chooseReminderTime,
                ),
                const Divider(),
                const ListTile(title: Text('Data')),
                ListTile(
                  leading: const Icon(Icons.archive_outlined),
                  title: const Text('Back up this phone'),
                  subtitle: const Text(
                    'Share a complete copy of plans, notes, and progress to save in Files or Drive.',
                  ),
                  onTap: () => _backup(context),
                ),
                ListTile(
                  leading: const Icon(Icons.file_upload_outlined),
                  title: const Text('Import plan JSON'),
                  onTap: () async {
                    try {
                      final files = await FilePicker.pickFiles(
                        type: FileType.custom,
                        allowedExtensions: ['json'],
                      );
                      if (files.isEmpty) return;
                      final bytes = await files.single.readAsBytes();
                      await database.importPlanJson(utf8.decode(bytes));
                    } catch (error) {
                      if (context.mounted) _showError(context, error);
                    }
                  },
                ),
                const ListTile(
                  title: Text('Plan exports'),
                  subtitle: Text(
                    'Open a plan and use its menu to export JSON or desktop-compatible CSV.',
                  ),
                ),
                ListTile(
                  leading: const Icon(Icons.sync),
                  title: const Text('Desktop pairing and sync'),
                  subtitle: const Text(
                    'Pair with the desktop over the same Wi-Fi network.',
                  ),
                  trailing: const Icon(Icons.chevron_right),
                  onTap: () => Navigator.of(context).push(
                    MaterialPageRoute<void>(
                      builder: (_) => SyncPage(database: database),
                    ),
                  ),
                ),
              ],
            ),
          ),
        );
      },
    ),
  );

  Future<void> _setTheme(ThemeMode mode) async {
    widget.themeMode.value = mode;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString('theme_mode', mode.name);
  }

  Future<void> _setAccent(String name) async {
    widget.accentName.value = name;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString('accent_name', name);
  }

  Future<void> _setPreference(String key, String value) async {
    final previous = _preferenceOverrides[key];
    setState(() => _preferenceOverrides[key] = value);
    try {
      await database.setMeta(key, value);
      if (key == 'pref_daily_goal') database.changed();
    } catch (error) {
      if (mounted) {
        setState(() {
          if (previous == null) {
            _preferenceOverrides.remove(key);
          } else {
            _preferenceOverrides[key] = previous;
          }
        });
        _showError(context, error);
      }
    }
  }

  Future<void> _setDailyReminderEnabled(bool enabled) async {
    const key = 'pref_daily_reminder_enabled';
    final previous = _preferenceOverrides[key];
    setState(() => _preferenceOverrides[key] = enabled ? '1' : '0');
    try {
      if (enabled && !await DailyReminderService.instance.requestPermission()) {
        if (mounted) {
          setState(() {
            if (previous == null) {
              _preferenceOverrides.remove(key);
            } else {
              _preferenceOverrides[key] = previous;
            }
          });
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(
              content: Text(
                'Allow notifications to turn on reading reminders.',
              ),
            ),
          );
        }
        return;
      }
      await database.setMeta(key, enabled ? '1' : '0');
      database.changed();
    } catch (error) {
      if (mounted) {
        setState(() {
          if (previous == null) {
            _preferenceOverrides.remove(key);
          } else {
            _preferenceOverrides[key] = previous;
          }
        });
        _showError(context, error);
      }
    }
  }

  Future<void> _chooseReminderTime() async {
    final hour =
        (int.tryParse(await database.meta('pref_daily_reminder_hour') ?? '') ??
                20)
            .clamp(0, 23);
    final minute =
        (int.tryParse(
                  await database.meta('pref_daily_reminder_minute') ?? '',
                ) ??
                0)
            .clamp(0, 59);
    if (!mounted) return;
    final selected = await showTimePicker(
      context: context,
      initialTime: TimeOfDay(hour: hour, minute: minute),
    );
    if (selected == null) return;
    final previousHour = _preferenceOverrides['reminder_hour'];
    final previousMinute = _preferenceOverrides['reminder_minute'];
    setState(() {
      _preferenceOverrides['reminder_hour'] = '${selected.hour}';
      _preferenceOverrides['reminder_minute'] = '${selected.minute}';
    });
    try {
      await database.setMeta('pref_daily_reminder_hour', '${selected.hour}');
      await database.setMeta(
        'pref_daily_reminder_minute',
        '${selected.minute}',
      );
      database.changed();
    } catch (error) {
      if (mounted) {
        setState(() {
          if (previousHour == null) {
            _preferenceOverrides.remove('reminder_hour');
          } else {
            _preferenceOverrides['reminder_hour'] = previousHour;
          }
          if (previousMinute == null) {
            _preferenceOverrides.remove('reminder_minute');
          } else {
            _preferenceOverrides['reminder_minute'] = previousMinute;
          }
        });
        _showError(context, error);
      }
    }
  }

  Future<void> _backup(BuildContext context) async {
    try {
      final directory = await getTemporaryDirectory();
      final stamp = DateTime.now().toIso8601String().replaceAll(
        RegExp(r'[^0-9]'),
        '',
      );
      final file = File(
        '${directory.path}${Platform.pathSeparator}learning-tracker-phone-$stamp.db',
      );
      await database.backupTo(file.path);
      await SharePlus.instance.share(
        ShareParams(
          files: [XFile(file.path, mimeType: 'application/vnd.sqlite3')],
          subject: 'Back up Learning Tracker',
        ),
      );
    } catch (error) {
      if (context.mounted) _showError(context, error);
    }
  }

  Widget _choiceRow(
    BuildContext context, {
    required String label,
    required String selected,
    required Map<String, String> choices,
    required ValueChanged<String> onSelected,
  }) => Padding(
    padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(label, style: Theme.of(context).textTheme.titleSmall),
        Wrap(
          spacing: 6,
          children: [
            for (final entry in choices.entries)
              ChoiceChip(
                label: Text(
                  entry.value,
                  style: TextStyle(
                    fontWeight: entry.key == selected
                        ? FontWeight.w700
                        : FontWeight.w500,
                  ),
                ),
                selected: entry.key == selected,
                onSelected: (_) => onSelected(entry.key),
              ),
          ],
        ),
      ],
    ),
  );
}

class SyncPage extends StatefulWidget {
  const SyncPage({required this.database, super.key});

  final AppDatabase database;

  @override
  State<SyncPage> createState() => _SyncPageState();
}

class _SyncPageState extends State<SyncPage> {
  late final SyncService _sync = SyncService(widget.database);
  final _label = TextEditingController();
  final _url = TextEditingController();
  final _token = TextEditingController();
  List<SavedConnection> _savedConnections = [];
  String? _activeUrl;
  bool _busy = false;
  String? _lastSync;

  @override
  void initState() {
    super.initState();
    _loadSavedConnection();
  }

  @override
  void dispose() {
    _label.dispose();
    _url.dispose();
    _token.dispose();
    super.dispose();
  }

  Future<void> _loadSavedConnection() async {
    try {
      _activeUrl = await _sync.url;
      _url.text = _activeUrl ?? '';
      _token.text = await _sync.token ?? '';
      _lastSync = await _sync.lastSyncAt;
      _savedConnections = await _sync.savedConnections();
      if (mounted) setState(() {});
    } catch (error) {
      if (mounted) _showError(context, error);
    }
  }

  Future<void> _scan() async {
    final code = await Navigator.of(context).push<String>(
      MaterialPageRoute(builder: (_) => const _PairingScannerPage()),
    );
    if (code == null) return;
    final pairing = SyncService.parsePairingCode(code);
    if (pairing == null) {
      if (mounted) {
        _showError(
          context,
          const SyncException(
            'That QR code is not a valid Learning Tracker pairing code.',
          ),
        );
      }
      return;
    }
    _url.text = pairing['url']!;
    _token.text = pairing['token']!;
    if (mounted) setState(() {});
  }

  Future<void> _pair() async {
    setState(() => _busy = true);
    var paired = false;
    try {
      await _sync.pair(_url.text, _token.text, label: _label.text);
      paired = true;
      _activeUrl = await _sync.url;
      _lastSync = await _sync.lastSyncAt;
      _savedConnections = await _sync.savedConnections();
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('Connected to Learning Tracker desktop.'),
          ),
        );
        setState(() {});
      }
    } on UnsyncedChangesException catch (error) {
      if (mounted) {
        final discard = await showDialog<bool>(
          context: context,
          builder: (context) => AlertDialog(
            title: const Text('Unsynced changes'),
            content: Text(error.message),
            actions: [
              TextButton(
                onPressed: () => Navigator.pop(context, false),
                child: const Text('Cancel'),
              ),
              FilledButton(
                onPressed: () => Navigator.pop(context, true),
                child: const Text('Discard and continue'),
              ),
            ],
          ),
        );
        if (discard == true) {
          try {
            await _sync.pair(
              _url.text,
              _token.text,
              discardUnsyncedChanges: true,
              label: _label.text,
            );
            paired = true;
            _activeUrl = await _sync.url;
            _lastSync = await _sync.lastSyncAt;
            _savedConnections = await _sync.savedConnections();
            if (mounted) {
              ScaffoldMessenger.of(context).showSnackBar(
                const SnackBar(
                  content: Text(
                    'Connected. The next sync will replace this device’s learning data.',
                  ),
                ),
              );
              setState(() {});
            }
          } catch (retryError) {
            if (mounted) _showError(context, retryError);
          }
        }
      }
    } catch (error) {
      if (mounted) _showError(context, error);
    } finally {
      if (mounted) setState(() => _busy = false);
    }
    if (paired && mounted) await _syncNow();
  }

  Future<void> _syncNow() async {
    setState(() => _busy = true);
    try {
      final report = await _sync.syncNow(deviceName: 'Android phone');
      _lastSync = await _sync.lastSyncAt;
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(
              'Sync complete: ${report.pushed} sent, ${report.pulled} received${report.reset ? ' (desktop history rebuilt)' : ''}.',
            ),
          ),
        );
        setState(() {});
        if (report.skipped.isNotEmpty || report.conflicts.isNotEmpty) {
          await showDialog<void>(
            context: context,
            builder: (context) => AlertDialog(
              title: const Text('Sync details'),
              content: SingleChildScrollView(
                child: Text(
                  [
                    if (report.skipped.isNotEmpty)
                      'Skipped:\n${report.skipped.join('\n')}',
                    if (report.conflicts.isNotEmpty)
                      'Conflicts:\n${report.conflicts.join('\n')}',
                  ].join('\n\n'),
                ),
              ),
              actions: [
                TextButton(
                  onPressed: () => Navigator.pop(context),
                  child: const Text('Close'),
                ),
              ],
            ),
          );
        }
      }
    } catch (error) {
      if (mounted) _showError(context, error);
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _unpair() async {
    await _sync.unpair();
    _activeUrl = null;
    _token.clear();
    if (mounted) setState(() {});
  }

  Future<void> _useSavedConnection(SavedConnection connection) async {
    _url.text = connection.url;
    _token.text = connection.token;
    _label.text = connection.label ?? '';
    if (mounted) setState(() {});
    await _pair();
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Desktop sync')),
    body: ListView(
      padding: const EdgeInsets.all(16),
      children: [
        const Text(
          'Connect to Learning Tracker on your computer. Keep both devices on the same Wi-Fi network; your computer and its desktop app must stay on while syncing.',
        ),
        const SizedBox(height: 18),
        TextField(
          controller: _label,
          textCapitalization: TextCapitalization.words,
          decoration: const InputDecoration(
            labelText: 'Network name (optional)',
            hintText: 'Home or Office',
          ),
        ),
        TextField(
          controller: _url,
          keyboardType: TextInputType.url,
          decoration: const InputDecoration(
            labelText: 'Computer address',
            hintText: '192.168.1.20:38427',
          ),
        ),
        TextField(
          controller: _token,
          obscureText: true,
          decoration: const InputDecoration(labelText: 'Pairing token'),
        ),
        Align(
          alignment: Alignment.centerLeft,
          child: TextButton.icon(
            onPressed: _busy ? null : _scan,
            icon: const Icon(Icons.qr_code_scanner),
            label: const Text('Scan pairing QR code'),
          ),
        ),
        const SizedBox(height: 8),
        FilledButton.icon(
          onPressed: _busy ? null : _pair,
          icon: const Icon(Icons.link),
          label: Text(_busy ? 'Please wait…' : 'Connect'),
        ),
        if (_savedConnections.isNotEmpty) ...[
          const SizedBox(height: 22),
          Text('Saved networks', style: Theme.of(context).textTheme.titleLarge),
          const SizedBox(height: 4),
          Text(
            'Save a connection for each Wi-Fi network. Select one when you move between home and office.',
            style: Theme.of(context).textTheme.bodySmall?.copyWith(
              color: Theme.of(context).colorScheme.onSurfaceVariant,
            ),
          ),
          const SizedBox(height: 10),
          for (final connection in _savedConnections)
            Card(
              child: Padding(
                padding: const EdgeInsets.all(14),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Icon(
                          Icons.wifi_outlined,
                          color: Theme.of(context).colorScheme.primary,
                        ),
                        const SizedBox(width: 10),
                        Expanded(
                          child: Text(
                            connection.label?.isNotEmpty == true
                                ? connection.label!
                                : connection.url,
                            style: Theme.of(context).textTheme.titleSmall
                                ?.copyWith(fontWeight: FontWeight.w700),
                          ),
                        ),
                        if (_activeUrl == connection.url)
                          const Icon(Icons.check_circle, size: 20),
                      ],
                    ),
                    Padding(
                      padding: const EdgeInsets.only(left: 34, top: 3),
                      child: SelectableText(
                        connection.url,
                        style: Theme.of(context).textTheme.bodySmall?.copyWith(
                          color: Theme.of(context).colorScheme.onSurfaceVariant,
                        ),
                      ),
                    ),
                    const SizedBox(height: 10),
                    SizedBox(
                      width: double.infinity,
                      child: OutlinedButton.icon(
                        onPressed: _busy || _activeUrl == connection.url
                            ? null
                            : () => _useSavedConnection(connection),
                        icon: Icon(
                          _activeUrl == connection.url
                              ? Icons.check
                              : Icons.swap_horiz,
                        ),
                        label: Text(
                          _activeUrl == connection.url
                              ? 'Current network'
                              : 'Use this network',
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            ),
        ],
        if (_token.text.trim().isNotEmpty) ...[
          const SizedBox(height: 16),
          OutlinedButton.icon(
            onPressed: _busy ? null : _syncNow,
            icon: const Icon(Icons.sync),
            label: const Text('Sync now'),
          ),
          if (_lastSync != null)
            Padding(
              padding: const EdgeInsets.only(top: 8),
              child: Text('Last successful sync: $_lastSync'),
            ),
          TextButton(
            onPressed: _busy ? null : _unpair,
            child: const Text('Unpair this device'),
          ),
        ],
      ],
    ),
  );
}

class _PairingScannerPage extends StatefulWidget {
  const _PairingScannerPage();

  @override
  State<_PairingScannerPage> createState() => _PairingScannerPageState();
}

class _PairingScannerPageState extends State<_PairingScannerPage> {
  bool _completed = false;

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('Scan pairing code')),
    body: MobileScanner(
      onDetect: (capture) {
        if (_completed) return;
        final value = capture.barcodes.firstOrNull?.rawValue;
        if (value == null) return;
        _completed = true;
        Navigator.of(context).pop(value);
      },
    ),
  );
}

class _EmptyState extends StatelessWidget {
  const _EmptyState({
    required this.icon,
    required this.title,
    required this.message,
    this.action,
  });
  final IconData icon;
  final String title;
  final String message;
  final Widget? action;

  @override
  Widget build(BuildContext context) => Center(
    child: Padding(
      padding: const EdgeInsets.all(28),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(icon, size: 44, color: Theme.of(context).colorScheme.primary),
          const SizedBox(height: 12),
          Text(
            title,
            style: Theme.of(context).textTheme.titleLarge,
            textAlign: TextAlign.center,
          ),
          const SizedBox(height: 6),
          Text(message, textAlign: TextAlign.center),
          if (action != null) ...[const SizedBox(height: 16), action!],
        ],
      ),
    ),
  );
}

Future<void> _exportPlan(
  BuildContext context,
  AppDatabase database,
  int id,
  String name,
) async {
  try {
    final data = await database.exportPlan(id);
    final directory = await getTemporaryDirectory();
    final safeName = name.replaceAll(RegExp(r'[^A-Za-z0-9._-]+'), '_');
    final file = File(
      '${directory.path}${Platform.pathSeparator}$safeName.json',
    );
    await file.writeAsString(const JsonEncoder.withIndent('  ').convert(data));
    await SharePlus.instance.share(
      ShareParams(files: [XFile(file.path)], subject: '$name plan'),
    );
  } catch (error) {
    if (context.mounted) _showError(context, error);
  }
}

Future<void> _exportPlanCsv(
  BuildContext context,
  AppDatabase database,
  int id,
  String name,
) async {
  try {
    final items = await database.treeForExport(id);
    final buffer = StringBuffer('\uFEFF');
    final fields = <String>[
      'level',
      'type',
      'name',
      'description',
      'priority',
      'completed',
      'content',
    ];
    String field(Object? value) =>
        '"${(value?.toString() ?? '').replaceAll('"', '""')}"';
    buffer.writeln(fields.join(','));
    void writeItems(List<Map<String, Object?>> rows, int level) {
      for (final item in rows) {
        final note = item['note'];
        final noteContent = note is Map ? note['content'] : '';
        buffer.writeln(
          [
            level,
            item['type'],
            item['name'],
            item['description'],
            item['priority'],
            item['completed'] == true ? 'TRUE' : 'FALSE',
            noteContent,
          ].map(field).join(','),
        );
        final children = item['children'];
        if (children is List) {
          writeItems(children.cast<Map<String, Object?>>(), level + 1);
        }
      }
    }

    writeItems(items, 1);
    final directory = await getTemporaryDirectory();
    final safeName = name.replaceAll(RegExp(r'[^A-Za-z0-9._-]+'), '_');
    final file = File(
      '${directory.path}${Platform.pathSeparator}$safeName.csv',
    );
    await file.writeAsString(buffer.toString(), flush: true);
    await SharePlus.instance.share(
      ShareParams(files: [XFile(file.path)], subject: '$name plan CSV'),
    );
  } catch (error) {
    if (context.mounted) _showError(context, error);
  }
}

String _today() {
  final now = DateTime.now();
  return '${now.year.toString().padLeft(4, '0')}-${now.month.toString().padLeft(2, '0')}-${now.day.toString().padLeft(2, '0')}';
}
