import 'dart:async';
import 'dart:math';

import 'package:flutter/foundation.dart';
import 'package:flutter_local_notifications/flutter_local_notifications.dart';
import 'package:flutter_timezone/flutter_timezone.dart';
import 'package:timezone/data/latest.dart' as tz_data;
import 'package:timezone/timezone.dart' as tz;

import 'app_database.dart';
import 'read_time.dart';

const _reminderCount = 30;
const _reminderIdBase = 74000;
const _reminderHourKey = 'pref_daily_reminder_hour';
const _reminderMinuteKey = 'pref_daily_reminder_minute';
const _reminderEnabledKey = 'pref_daily_reminder_enabled';
const _channelId = 'daily_short_read';
const _channelName = 'Daily Short Read';
const _maxReminderMinutes = 15;

List<T> shuffledReminderTopics<T>(List<T> topics, int count, {Random? random}) {
  if (topics.isEmpty || count <= 0) return const [];
  final picker = random ?? Random();
  final selected = <T>[];
  while (selected.length < count) {
    final shuffled = [...topics]..shuffle(picker);
    selected.addAll(shuffled.take(count - selected.length));
  }
  return selected;
}

List<Map<String, Object?>> eligibleReminderTopics(
  List<Map<String, Object?>> topics,
) => topics.where((topic) {
  final candidate = ShortReadCandidate.fromRow(topic);
  return candidate.minutes > 0 && candidate.minutes <= _maxReminderMinutes;
}).toList();

class DailyReminderService {
  DailyReminderService._();

  static final instance = DailyReminderService._();

  final FlutterLocalNotificationsPlugin _notifications =
      FlutterLocalNotificationsPlugin();
  AppDatabase? _database;
  void Function(int itemId)? _onTopicSelected;
  Timer? _scheduleRefreshTimer;
  bool _refreshInProgress = false;
  bool _refreshAgain = false;
  bool _initialized = false;
  bool get isInitialized => _initialized;

  Future<int?> initialize(
    AppDatabase database, {
    required void Function(int itemId) onTopicSelected,
  }) async {
    if (!identical(_database, database)) {
      _database?.revision.removeListener(_onDatabaseChanged);
      database.revision.addListener(_onDatabaseChanged);
    }
    _database = database;
    _onTopicSelected = onTopicSelected;
    tz_data.initializeTimeZones();
    final timeZone = await FlutterTimezone.getLocalTimezone();
    tz.setLocalLocation(tz.getLocation(timeZone.identifier));

    await _notifications.initialize(
      settings: const InitializationSettings(
        android: AndroidInitializationSettings('ic_notification'),
      ),
      onDidReceiveNotificationResponse: _handleNotificationResponse,
    );
    await _notifications
        .resolvePlatformSpecificImplementation<
          AndroidFlutterLocalNotificationsPlugin
        >()
        ?.createNotificationChannel(
          const AndroidNotificationChannel(
            _channelId,
            _channelName,
            description: 'A daily reminder to read an unread topic.',
            importance: Importance.defaultImportance,
          ),
        );
    _initialized = true;

    final launchDetails = await _notifications
        .getNotificationAppLaunchDetails();
    if (launchDetails?.didNotificationLaunchApp != true) return null;
    return int.tryParse(launchDetails?.notificationResponse?.payload ?? '');
  }

  void dispose() {
    _scheduleRefreshTimer?.cancel();
    _scheduleRefreshTimer = null;
    _database?.revision.removeListener(_onDatabaseChanged);
    _database = null;
    _onTopicSelected = null;
    _refreshAgain = false;
    _initialized = false;
  }

  Future<bool> requestPermission() async {
    if (!_initialized) {
      throw StateError('Daily reminder notifications are not initialized.');
    }
    final android = _notifications
        .resolvePlatformSpecificImplementation<
          AndroidFlutterLocalNotificationsPlugin
        >();
    return await android?.requestNotificationsPermission() ?? true;
  }

  Future<void> refreshSchedule() async {
    if (_refreshInProgress) {
      _refreshAgain = true;
      return;
    }

    _refreshInProgress = true;
    try {
      do {
        _refreshAgain = false;
        await _refreshScheduleNow();
      } while (_refreshAgain);
    } finally {
      _refreshInProgress = false;
    }
  }

  Future<void> _refreshScheduleNow() async {
    final database = _database;
    if (database == null || !_initialized) {
      throw StateError('Daily reminder service has not been initialized.');
    }

    final pending = await _notifications.pendingNotificationRequests();
    for (final request in pending) {
      if (request.id >= _reminderIdBase &&
          request.id < _reminderIdBase + _reminderCount) {
        await _notifications.cancel(id: request.id);
      }
    }

    if (await database.meta(_reminderEnabledKey) != '1') return;
    final topics = eligibleReminderTopics(await database.unreadNotes());
    if (topics.isEmpty) return;

    final hour =
        int.tryParse(await database.meta(_reminderHourKey) ?? '') ?? 20;
    final minute =
        int.tryParse(await database.meta(_reminderMinuteKey) ?? '') ?? 0;
    if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
      throw const FormatException('The saved daily reminder time is invalid.');
    }

    final now = tz.TZDateTime.now(tz.local);
    final today = tz.TZDateTime(
      tz.local,
      now.year,
      now.month,
      now.day,
      hour,
      minute,
    );
    final firstDayOffset = today.isAfter(now) ? 0 : 1;
    final selections = shuffledReminderTopics(topics, _reminderCount);
    const details = NotificationDetails(
      android: AndroidNotificationDetails(
        _channelId,
        _channelName,
        channelDescription: 'A daily reminder to read an unread topic.',
        importance: Importance.defaultImportance,
        priority: Priority.defaultPriority,
      ),
    );

    for (var index = 0; index < _reminderCount; index++) {
      final day = tz.TZDateTime(
        tz.local,
        now.year,
        now.month,
        now.day + firstDayOffset + index,
        hour,
        minute,
      );
      final topic = selections[index];
      await _notifications.zonedSchedule(
        id: _reminderIdBase + index,
        title: 'Your daily Short Read',
        body: '"${topic['name']}" from ${topic['plan_name']} is ready to read.',
        scheduledDate: day,
        notificationDetails: details,
        androidScheduleMode: AndroidScheduleMode.inexactAllowWhileIdle,
        payload: '${topic['id']}',
      );
    }
  }

  void _handleNotificationResponse(NotificationResponse response) {
    final itemId = int.tryParse(response.payload ?? '');
    if (itemId == null) return;
    _onTopicSelected?.call(itemId);
  }

  void _onDatabaseChanged() {
    _scheduleRefreshTimer?.cancel();
    _scheduleRefreshTimer = Timer(const Duration(milliseconds: 500), () {
      unawaited(_refreshAfterDatabaseChange());
    });
  }

  Future<void> _refreshAfterDatabaseChange() async {
    try {
      await refreshSchedule();
    } catch (error, stackTrace) {
      FlutterError.reportError(
        FlutterErrorDetails(
          exception: error,
          stack: stackTrace,
          library: 'daily reading reminder',
        ),
      );
    }
  }
}
