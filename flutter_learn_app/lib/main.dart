import 'dart:async';
import 'dart:math';

import 'package:material_ui/material_ui.dart';

import 'app.dart';
import 'data/app_database.dart';
import 'data/daily_reminder_service.dart';
import 'data/read_time.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final database = AppDatabase();
  await database.open();
  int? initialReminderTopic;
  Object? reminderInitializationError;
  try {
    initialReminderTopic = await DailyReminderService.instance.initialize(
      database,
      onTopicSelected: (itemId) {
        unawaited(_openReminderTopic(database, itemId));
        _refreshReminderSchedule();
      },
    );
  } catch (error, stackTrace) {
    reminderInitializationError = error;
    DailyReminderService.instance.dispose();
    FlutterError.reportError(
      FlutterErrorDetails(
        exception: error,
        stack: stackTrace,
        library: 'daily reading reminder initialization',
      ),
    );
  }
  runApp(LearningTrackerApp(database: database));
  WidgetsBinding.instance.addPostFrameCallback((_) {
    if (DailyReminderService.instance.isInitialized) {
      _refreshReminderSchedule();
    }
    if (reminderInitializationError != null) {
      final context = learningTrackerNavigatorKey.currentContext;
      if (context != null) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('Daily reading reminders could not be initialized.'),
          ),
        );
      }
    }
    if (initialReminderTopic != null) {
      unawaited(_openReminderTopic(database, initialReminderTopic));
    }
  });
}

void _refreshReminderSchedule() {
  unawaited(
    DailyReminderService.instance.refreshSchedule().catchError((
      Object error,
      StackTrace stackTrace,
    ) {
      FlutterError.reportError(
        FlutterErrorDetails(
          exception: error,
          stack: stackTrace,
          library: 'daily reading reminder',
        ),
      );
    }),
  );
}

Future<void> _openReminderTopic(
  AppDatabase database,
  int requestedItemId,
) async {
  final unreadTopics = await database.unreadNotes();
  final eligibleTopics = unreadTopics.where((topic) {
    final candidate = ShortReadCandidate.fromRow(topic);
    return candidate.minutes > 0 && candidate.minutes <= 15;
  }).toList();
  final matching = eligibleTopics
      .where((topic) => topic['id'] == requestedItemId)
      .toList();
  final selected = matching.isNotEmpty
      ? matching.first
      : eligibleTopics.isEmpty
      ? null
      : eligibleTopics[Random().nextInt(eligibleTopics.length)];
  WidgetsBinding.instance.addPostFrameCallback((_) {
    learningTrackerNavigatorKey.currentState?.push(
      MaterialPageRoute<void>(
        builder: (_) => selected == null
            ? ShortReadPage(database: database)
            : ReaderPage(database: database, itemId: selected['id'] as int),
      ),
    );
  });
}
