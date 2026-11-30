import 'dart:async';
import 'dart:convert';
import 'dart:io';

import 'package:http/http.dart' as http;
import 'package:sqflite/sqflite.dart';
import 'package:uuid/uuid.dart';

import 'app_database.dart';

class SyncException implements Exception {
  const SyncException(this.message);
  final String message;

  @override
  String toString() => message;
}

class UnsyncedChangesException extends SyncException {
  const UnsyncedChangesException(super.message);
}

class SyncReport {
  const SyncReport({
    required this.pushed,
    required this.pulled,
    required this.appliedOnServer,
    required this.reset,
    required this.skipped,
    required this.conflicts,
  });

  final int pushed;
  final int pulled;
  final int appliedOnServer;
  final bool reset;
  final List<String> skipped;
  final List<String> conflicts;
}

class SavedConnection {
  const SavedConnection({
    required this.label,
    required this.url,
    required this.token,
  });

  final String? label;
  final String url;
  final String token;

  Map<String, Object?> toJson() => {'label': label, 'url': url, 'token': token};
}

class _Change {
  const _Change({
    required this.entity,
    required this.key,
    required this.changedAt,
    required this.deleted,
    required this.data,
  });

  final String entity;
  final String key;
  final String changedAt;
  final bool deleted;
  final Map<String, Object?>? data;

  Map<String, Object?> toJson() => {
    'entity': entity,
    'key': key,
    'changedAt': changedAt,
    'deleted': deleted,
    'data': data,
  };

  factory _Change.fromJson(Map<String, dynamic> json) => _Change(
    entity: json['entity'] as String,
    key: json['key'] as String,
    changedAt: json['changedAt'] as String,
    deleted: json['deleted'] == true,
    data: json['data'] is Map
        ? Map<String, Object?>.from(json['data'] as Map)
        : null,
  );
}

class SyncService {
  SyncService(this.database);

  final AppDatabase database;
  static const int protocol = 1;
  static const List<String> _entityOrder = [
    'plan',
    'item',
    'note',
    'link',
    'timeLog',
    'itemTag',
    'review',
    'confidence',
    'flashcard',
  ];

  Future<String?> get url => database.meta('sync_url');
  Future<String?> get token => database.meta('sync_token');
  Future<String?> get lastSyncAt => database.meta('sync_last_at');

  Future<List<SavedConnection>> savedConnections() async {
    final value = await database.meta('sync_saved_connections');
    if (value == null || value.isEmpty) {
      final activeUrl = await url;
      final activeToken = await token;
      if (activeUrl == null || activeToken == null) return const [];
      return [SavedConnection(label: null, url: activeUrl, token: activeToken)];
    }

    Object? decoded;
    try {
      decoded = jsonDecode(value);
    } on FormatException catch (error) {
      throw SyncException('Saved networks could not be read: ${error.message}');
    }
    if (decoded is! List) {
      throw const SyncException('Saved networks have an invalid format.');
    }

    final result = <SavedConnection>[];
    for (final entry in decoded) {
      if (entry is! Map ||
          (entry['label'] != null && entry['label'] is! String) ||
          entry['url'] is! String ||
          entry['token'] is! String ||
          (entry['token'] as String).isEmpty) {
        throw const SyncException(
          'A saved network is invalid. Pair with that computer again.',
        );
      }
      result.add(
        SavedConnection(
          label: entry['label'] as String?,
          url: entry['url'] as String,
          token: entry['token'] as String,
        ),
      );
    }
    return result;
  }

  static String normalizeUrl(String raw) {
    var value = raw.trim().replaceFirst(RegExp(r'/+$'), '');
    final explicitScheme = RegExp(r'^[A-Za-z][A-Za-z0-9+.-]*://')
        .hasMatch(value);
    if (explicitScheme &&
        !value.startsWith(RegExp(r'https?://', caseSensitive: false))) {
      throw const SyncException('The sync address must use HTTP or HTTPS.');
    }
    if (!explicitScheme) {
      value = 'http://$value';
    }
    final uri = Uri.tryParse(value);
    if (uri == null || !uri.hasAuthority || uri.host.isEmpty) {
      throw const SyncException(
        'Enter a valid computer address, such as 192.168.1.20:38427.',
      );
    }
    if (uri.scheme != 'http' && uri.scheme != 'https') {
      throw const SyncException('The sync address must use HTTP or HTTPS.');
    }
    return value;
  }

  static Map<String, String>? parsePairingCode(String value) {
    try {
      final decoded = jsonDecode(value);
      if (decoded is Map &&
          decoded['url'] is String &&
          decoded['token'] is String &&
          (decoded['token'] as String).isNotEmpty) {
        return {
          'url': normalizeUrl(decoded['url'] as String),
          'token': decoded['token'] as String,
        };
      }
    } on FormatException {
      return null;
    } on SyncException {
      return null;
    }
    return null;
  }

  Future<Map<String, Object?>> pair(
    String rawUrl,
    String rawToken, {
    bool discardUnsyncedChanges = false,
    String? label,
  }) async {
    final base = normalizeUrl(rawUrl);
    final token = rawToken.trim();
    if (token.isEmpty) {
      throw const SyncException(
        'Enter the pairing token from the desktop app.',
      );
    }
    final ping = await _request('$base/api/sync/ping', token, method: 'GET');
    if (ping['app'] != 'learning-tracker') {
      throw const SyncException(
        'That address is not a Learning Tracker desktop app.',
      );
    }
    if (ping['protocol'] != protocol) {
      throw SyncException(
        'The desktop sync protocol is ${ping['protocol']}; this app supports protocol $protocol.',
      );
    }
    final oldUrl = await url;
    final historyUrl = await database.meta('sync_history_url');
    final historyEpoch = await database.meta('sync_history_epoch');
    final serverEpoch = ping['epoch'] as String?;
    final sameComputer =
        historyUrl != null &&
        (historyUrl == base ||
            (serverEpoch != null && historyEpoch == serverEpoch));
    final otherComputer = historyUrl != null && !sameComputer;
    final pushedSeq =
        int.tryParse(await database.meta('sync_pushed_seq') ?? '') ?? 0;
    final pending =
        (await database.db.rawQuery(
              'SELECT COUNT(*) AS n FROM sync_change WHERE origin IS NULL AND seq > ?',
              [pushedSeq],
            )).first['n']
            as int;
    if (otherComputer && pending > 0 && !discardUnsyncedChanges) {
      throw UnsyncedChangesException(
        'This device has $pending change(s) not yet sent to $historyUrl. Pairing with another computer will replace its learning data. Sync first, or confirm that you want to discard those changes.',
      );
    }
    final connections = [...await savedConnections()];
    final trimmedLabel = label?.trim();
    final nextConnection = SavedConnection(
      label: trimmedLabel == null || trimmedLabel.isEmpty ? null : trimmedLabel,
      url: base,
      token: token,
    );
    final connectionIndex = connections.indexWhere(
      (connection) => connection.url == base,
    );
    if (connectionIndex < 0) {
      connections.add(nextConnection);
    } else {
      connections[connectionIndex] = nextConnection;
    }
    await database.db.transaction((txn) async {
      if (oldUrl != base && !sameComputer) {
        await _setMeta(txn, 'sync_since', '0');
        await txn.delete('app_meta', where: "key = 'sync_server_epoch'");
        await txn.delete('app_meta', where: "key = 'sync_last_at'");
      }
      if (otherComputer) await _setMeta(txn, 'sync_rebuild', '1');
      await txn.insert('app_meta', {
        'key': 'sync_url',
        'value': base,
      }, conflictAlgorithm: ConflictAlgorithm.replace);
      await txn.insert('app_meta', {
        'key': 'sync_token',
        'value': token,
      }, conflictAlgorithm: ConflictAlgorithm.replace);
      await _setMeta(
        txn,
        'sync_saved_connections',
        jsonEncode(
          connections.map((connection) => connection.toJson()).toList(),
        ),
      );
    });
    database.changed();
    return ping;
  }

  Future<void> unpair() async {
    await database.db.delete(
      'app_meta',
      where: "key IN ('sync_url', 'sync_token')",
    );
    database.changed();
  }

  Future<SyncReport> syncNow({String? deviceName}) async {
    final base = await url;
    final accessToken = await token;
    if (base == null || accessToken == null) {
      throw const SyncException('Pair with your computer first.');
    }
    final deviceId = await _deviceId();
    final epoch = await database.meta('sync_server_epoch');
    final rebuild = await database.meta('sync_rebuild') == '1';
    final since = rebuild
        ? 0
        : int.tryParse(await database.meta('sync_since') ?? '') ?? 0;
    final pushedSeq =
        int.tryParse(await database.meta('sync_pushed_seq') ?? '') ?? 0;
    final pushedUpTo = await _maxSequence();
    final localChanges = rebuild ? <_Change>[] : await _localChanges(pushedSeq);
    var request = <String, Object?>{
      'protocol': protocol,
      'deviceId': deviceId,
      'deviceName': deviceName,
      'epoch': rebuild ? null : epoch,
      'since': since,
      'clientNow': DateTime.now().toUtc().toIso8601String(),
      'changes': localChanges.map((change) => change.toJson()).toList(),
    };
    var reportPushed = localChanges.length;
    var pulled = 0;
    var appliedOnServer = 0;
    var reset = false;
    var first = true;
    final skipped = <String>[];
    final conflicts = <String>[];

    while (true) {
      final response = await _request(
        '$base/api/sync',
        accessToken,
        method: 'POST',
        body: request,
      );
      if (response['protocol'] != protocol) {
        throw const SyncException(
          'The desktop answered with an unsupported sync protocol.',
        );
      }
      final responseEpoch = response['epoch'] as String?;
      if (responseEpoch == null) {
        throw const SyncException(
          'The desktop returned an invalid sync response.',
        );
      }
      final serverChanges = (response['changes'] as List? ?? const [])
          .whereType<Map>()
          .map((change) => _Change.fromJson(Map<String, dynamic>.from(change)))
          .toList();
      await database.db.transaction((txn) async {
        if (first && (response['reset'] == true || rebuild)) {
          reset = response['reset'] == true || rebuild;
          await txn.insert('app_meta', {
            'key': 'sync_suppress',
            'value': '1',
          }, conflictAlgorithm: ConflictAlgorithm.replace);
          await txn.delete('learning_plan');
          await txn.delete('tag');
          await txn.delete('sync_change');
        } else {
          await txn.insert('app_meta', {
            'key': 'sync_suppress',
            'value': '1',
          }, conflictAlgorithm: ConflictAlgorithm.replace);
        }
        final beforeApply = await _maxSequence(txn);
        final result = await _applyChanges(txn, serverChanges, pushedUpTo);
        pulled += result.$1;
        skipped.addAll(result.$2);
        final serverKeys = serverChanges.map(
          (change) => [change.entity, change.key],
        );
        for (final pair in serverKeys) {
          await txn.update(
            'sync_change',
            {'origin': 'server'},
            where:
                'entity = ? AND key = ? AND (origin IS NOT NULL OR seq <= ?)',
            whereArgs: [pair[0], pair[1], pushedUpTo],
          );
        }
        await txn.update(
          'sync_change',
          {'origin': 'server'},
          where: "seq > ? AND origin IS NULL",
          whereArgs: [beforeApply],
        );
        await txn.delete('app_meta', where: "key = 'sync_suppress'");
        if (first) {
          appliedOnServer = response['applied'] as int? ?? 0;
          for (final value in (response['skipped'] as List? ?? const [])) {
            if (value is Map) {
              skipped.add('${value['entity']}: ${value['reason']}');
            }
          }
          for (final value in (response['conflicts'] as List? ?? const [])) {
            if (value is Map) {
              conflicts.add('${value['entity']}: ${value['resolution']}');
            }
          }
        }
        if (response['more'] != true) {
          final cursor = response['cursor'];
          if (cursor is! int) {
            throw const SyncException(
              'The desktop returned an invalid sync cursor.',
            );
          }
          await _setMeta(txn, 'sync_since', '$cursor');
          await _setMeta(txn, 'sync_server_epoch', responseEpoch);
          await _setMeta(
            txn,
            'sync_pushed_seq',
            '${reset ? await _maxSequence(txn) : pushedUpTo}',
          );
          await _setMeta(
            txn,
            'sync_last_at',
            DateTime.now().toUtc().toIso8601String(),
          );
          await _setMeta(txn, 'sync_history_url', base);
          await _setMeta(txn, 'sync_history_epoch', responseEpoch);
          await txn.delete('app_meta', where: "key = 'sync_rebuild'");
        }
      });
      database.changed();
      if (response['more'] != true) {
        return SyncReport(
          pushed: reportPushed,
          pulled: pulled,
          appliedOnServer: appliedOnServer,
          reset: reset,
          skipped: skipped,
          conflicts: conflicts,
        );
      }
      final cursor = response['cursor'];
      if (cursor is! int) {
        throw const SyncException(
          'The desktop returned an invalid sync cursor.',
        );
      }
      request = {
        'protocol': protocol,
        'deviceId': deviceId,
        'deviceName': deviceName,
        'epoch': responseEpoch,
        'since': cursor,
        'clientNow': DateTime.now().toUtc().toIso8601String(),
        'changes': const [],
      };
      first = false;
      reportPushed = 0;
    }
  }

  Future<Map<String, dynamic>> _request(
    String url,
    String token, {
    required String method,
    Map<String, Object?>? body,
  }) async {
    final uri = Uri.parse(url);
    final client = http.Client();
    http.Response response;
    try {
      response = method == 'GET'
          ? await client
                .get(
                  uri,
                  headers: {
                    'Authorization': 'Bearer $token',
                    'Accept': 'application/json',
                  },
                )
                .timeout(const Duration(seconds: 60))
          : await client
                .post(
                  uri,
                  headers: {
                    'Authorization': 'Bearer $token',
                    'Content-Type': 'application/json',
                    'Accept': 'application/json',
                  },
                  body: jsonEncode(body),
                )
                .timeout(const Duration(seconds: 60));
    } on SocketException {
      throw const SyncException(
        'Cannot reach the computer. Check that it is on, the desktop app is running, and both devices share Wi-Fi.',
      );
    } on TimeoutException {
      throw const SyncException(
        'The computer did not respond in time. Check the network and try again.',
      );
    } on FormatException {
      throw const SyncException('The sync address is invalid.');
    } finally {
      client.close();
    }
    if (response.statusCode == 401) {
      throw const SyncException(
        'The pairing token is wrong or was reset. Pair with the computer again.',
      );
    }
    if (response.statusCode == 403) {
      throw const SyncException(
        'The computer refused the connection. Check its phone-sync settings and update the desktop app.',
      );
    }
    if (response.statusCode == 409) {
      throw const SyncException(
        'The desktop uses a different sync protocol. Update both apps.',
      );
    }
    if (response.statusCode < 200 || response.statusCode >= 300) {
      var message = 'HTTP ${response.statusCode}';
      try {
        final error = jsonDecode(response.body);
        if (error is Map && error['message'] is String) {
          message = error['message'] as String;
        }
      } on FormatException {
        // Keep the HTTP status when the server does not return JSON.
      }
      throw SyncException('Sync failed on the computer: $message');
    }
    final value = jsonDecode(response.body);
    if (value is! Map<String, dynamic>) {
      throw const SyncException('The desktop returned an invalid response.');
    }
    return value;
  }

  Future<String> _deviceId() async {
    final existing = await database.meta('sync_device_id');
    if (existing != null && existing.isNotEmpty) return existing;
    final id = const Uuid().v4();
    await database.setMeta('sync_device_id', id);
    return id;
  }

  Future<int> _maxSequence([DatabaseExecutor? executor]) async {
    final rows = await (executor ?? database.db).rawQuery(
      'SELECT COALESCE(MAX(seq), 0) AS n FROM sync_change',
    );
    return rows.first['n'] as int;
  }

  Future<List<_Change>> _localChanges(int pushedSeq) async {
    final rows = await database.db.query(
      'sync_change',
      where: 'origin IS NULL AND seq > ?',
      whereArgs: [pushedSeq],
      orderBy: 'seq',
    );
    final changes = <_Change>[];
    for (final row in rows) {
      final entity = row['entity'] as String;
      final key = row['key'] as String;
      final deleted = row['deleted'] == 1;
      final data = deleted ? null : await _snapshot(entity, key);
      changes.add(
        _Change(
          entity: entity,
          key: key,
          changedAt: row['changed_at'] as String,
          deleted: deleted || data == null,
          data: data,
        ),
      );
    }
    return changes;
  }

  Future<Map<String, Object?>?> _snapshot(String entity, String key) async {
    final db = database.db;
    switch (entity) {
      case 'plan':
        return _first(
          db,
          '''
          SELECT name, description, status, target_date AS targetDate,
            created_at AS createdAt, updated_at AS updatedAt
          FROM learning_plan WHERE external_id = ?
        ''',
          [key],
        );
      case 'item':
        final item = await _first(
          db,
          '''
          SELECT p.external_id AS planKey, parent.external_id AS parentKey,
            i.item_type AS type, i.name, i.description, i.priority,
            i.is_completed AS completed, i.completed_at AS completedAt,
            i.display_order AS displayOrder, i.created_at AS createdAt, i.updated_at AS updatedAt
          FROM learning_item i
          JOIN learning_plan p ON p.id = i.plan_id
          LEFT JOIN learning_item parent ON parent.id = i.parent_id
          WHERE i.external_id = ?
        ''',
          [key],
        );
        if (item != null) item['completed'] = item['completed'] == 1;
        return item;
      case 'note':
        return _first(
          db,
          '''
          SELECT i.external_id AS itemKey, n.content, n.format, n.updated_at AS updatedAt
          FROM item_note n JOIN learning_item i ON i.id = n.item_id
          WHERE i.external_id = ?
        ''',
          [key],
        );
      case 'link':
        return _first(
          db,
          '''
          SELECT i.external_id AS itemKey, l.url, l.title, l.display_order AS displayOrder,
            l.created_at AS createdAt
          FROM item_link l JOIN learning_item i ON i.id = l.item_id
          WHERE l.external_id = ?
        ''',
          [key],
        );
      case 'timeLog':
        return _first(
          db,
          '''
          SELECT i.external_id AS itemKey, t.minutes, t.logged_at AS loggedAt
          FROM time_log t JOIN learning_item i ON i.id = t.item_id
          WHERE t.external_id = ?
        ''',
          [key],
        );
      case 'itemTag':
        final split = _split(key);
        return _first(db, '''
          SELECT i.external_id AS itemKey, t.name AS tagName
          FROM item_tag it JOIN learning_item i ON i.id = it.item_id
          JOIN tag t ON t.id = it.tag_id
          WHERE i.external_id = ? AND lower(t.name) = ?
        ''', split);
      case 'review':
        return _first(
          db,
          '''
          SELECT i.external_id AS itemKey, r.stage, r.due_on AS dueOn,
            r.last_reviewed_at AS lastReviewedAt
          FROM item_review r JOIN learning_item i ON i.id = r.item_id
          WHERE i.external_id = ?
        ''',
          [key],
        );
      case 'confidence':
        return _first(
          db,
          '''
          SELECT i.external_id AS itemKey, c.level, c.rated_at AS ratedAt
          FROM item_confidence c JOIN learning_item i ON i.id = c.item_id
          WHERE i.external_id = ?
        ''',
          [key],
        );
      case 'flashcard':
        final split = _split(key);
        return _first(db, '''
          SELECT i.external_id AS itemKey, f.card_key AS cardKey, f.stage,
            f.due_on AS dueOn, f.last_reviewed_at AS lastReviewedAt
          FROM flashcard f JOIN learning_item i ON i.id = f.item_id
          WHERE i.external_id = ? AND f.card_key = ?
        ''', split);
      default:
        return null;
    }
  }

  Future<(int, List<String>)> _applyChanges(
    Transaction txn,
    List<_Change> changes,
    int pushedUpTo,
  ) async {
    var applied = 0;
    final skipped = <String>[];
    final parents = <String, (int, int?)>{};

    Future<void> applyOne(_Change change) async {
      final local = await txn.query(
        'sync_change',
        columns: ['seq', 'origin'],
        where: 'entity = ? AND key = ?',
        whereArgs: [change.entity, change.key],
        limit: 1,
      );
      if (local.isNotEmpty &&
          local.first['origin'] == null &&
          (local.first['seq'] as int) > pushedUpTo) {
        return;
      }
      final reason = await _applyOne(txn, change, parents);
      if (reason == null) {
        applied++;
      } else {
        skipped.add('${change.entity} ${change.key}: $reason');
      }
    }

    for (final entity in _entityOrder) {
      var pending = changes
          .where((change) => change.entity == entity && !change.deleted)
          .toList();
      if (entity == 'item') {
        var progress = true;
        while (pending.isNotEmpty && progress) {
          progress = false;
          final retry = <_Change>[];
          for (final change in pending) {
            final parentKey = _text(change.data, 'parentKey');
            final parentExists =
                parentKey == null ||
                (await txn.query(
                  'learning_item',
                  columns: ['id'],
                  where: 'external_id = ?',
                  whereArgs: [parentKey],
                  limit: 1,
                )).isNotEmpty;
            if (!parentExists &&
                pending.any((other) => other.key == parentKey)) {
              retry.add(change);
            } else {
              await applyOne(change);
              progress = true;
            }
          }
          pending = retry;
        }
        skipped.addAll(
          pending.map((change) => 'item ${change.key}: PARENT_DELETED'),
        );
      } else {
        for (final change in pending) {
          await applyOne(change);
        }
      }
    }
    for (final entity in _entityOrder.reversed) {
      for (final change in changes.where(
        (change) => change.entity == entity && change.deleted,
      )) {
        await applyOne(change);
      }
    }
    for (final pair in parents.values) {
      final planId = pair.$1;
      final parentId = pair.$2;
      final siblings = await txn.query(
        'learning_item',
        columns: ['id'],
        where: 'plan_id = ? AND parent_id IS ?',
        whereArgs: [planId, parentId],
        orderBy: 'display_order, updated_at, id',
      );
      for (var index = 0; index < siblings.length; index++) {
        await txn.update(
          'learning_item',
          {'display_order': index},
          where: 'id = ? AND display_order <> ?',
          whereArgs: [siblings[index]['id'], index],
        );
      }
    }
    return (applied, skipped);
  }

  Future<String?> _applyOne(
    Transaction txn,
    _Change change,
    Map<String, (int, int?)> parents,
  ) async {
    final data = change.data;
    if (change.key.isEmpty || (!change.deleted && data == null)) {
      return 'INVALID';
    }
    final now = DateTime.now().toUtc().toIso8601String();
    switch (change.entity) {
      case 'plan':
        final existing = await _first(
          txn,
          'SELECT id FROM learning_plan WHERE external_id = ?',
          [change.key],
        );
        if (change.deleted) {
          if (existing != null) {
            await txn.delete(
              'learning_plan',
              where: 'id = ?',
              whereArgs: [existing['id']],
            );
          }
          return null;
        }
        final name = _text(data, 'name');
        final status = _text(data, 'status');
        if (name == null ||
            name.trim().isEmpty ||
            (status != 'ACTIVE' && status != 'ARCHIVED')) {
          return 'INVALID';
        }
        final availableName = await _freePlanName(txn, name, change.key);
        final values = {
          'name': availableName,
          'description': _text(data, 'description'),
          'status': status,
          'target_date': _text(data, 'targetDate'),
          'updated_at': _text(data, 'updatedAt') ?? now,
        };
        if (existing == null) {
          await txn.insert('learning_plan', {
            'external_id': change.key,
            ...values,
            'created_at': _text(data, 'createdAt') ?? now,
          });
        } else {
          await txn.update(
            'learning_plan',
            values,
            where: 'id = ?',
            whereArgs: [existing['id']],
          );
        }
        return null;
      case 'item':
        final existing = await _first(
          txn,
          'SELECT id, plan_id, parent_id FROM learning_item WHERE external_id = ?',
          [change.key],
        );
        if (change.deleted) {
          if (existing != null) {
            final oldPlan = existing['plan_id'] as int;
            final oldParent = existing['parent_id'] as int?;
            parents['$oldPlan/$oldParent'] = (oldPlan, oldParent);
            await txn.delete(
              'learning_item',
              where: 'id = ?',
              whereArgs: [existing['id']],
            );
          }
          return null;
        }
        final planKey = _text(data, 'planKey');
        final parentKey = _text(data, 'parentKey');
        final plan = planKey == null
            ? null
            : await _first(
                txn,
                'SELECT id FROM learning_plan WHERE external_id = ?',
                [planKey],
              );
        if (plan == null) return 'PLAN_DELETED';
        final parent = parentKey == null
            ? null
            : await _first(
                txn,
                'SELECT id, plan_id FROM learning_item WHERE external_id = ?',
                [parentKey],
              );
        if (parentKey != null && parent == null) return 'PARENT_DELETED';
        if (parent != null && parent['plan_id'] != plan['id']) return 'INVALID';
        final newParentId = parent?['id'] as int?;
        if (existing != null && newParentId != null) {
          final cycle = await _first(
            txn,
            '''
            WITH RECURSIVE descendants(id) AS (
              SELECT id FROM learning_item WHERE id = ?
              UNION
              SELECT child.id FROM learning_item child JOIN descendants d ON child.parent_id = d.id
            )
            SELECT 1 AS found FROM descendants WHERE id = ?
          ''',
            [existing['id'], newParentId],
          );
          if (cycle != null) return 'CYCLE';
        }
        final type = _text(data, 'type');
        final name = _text(data, 'name');
        final order = data?['displayOrder'];
        if ((type != 'MODULE' && type != 'TOPIC') ||
            name == null ||
            name.trim().isEmpty) {
          return 'INVALID';
        }
        final values = {
          'plan_id': plan['id'],
          'parent_id': newParentId,
          'item_type': type,
          'name': name,
          'description': _text(data, 'description'),
          'priority': _text(data, 'priority'),
          'is_completed': data?['completed'] == true ? 1 : 0,
          'completed_at': _text(data, 'completedAt'),
          'display_order': order is int && order >= 0 ? order : 0,
          'updated_at': _text(data, 'updatedAt') ?? now,
        };
        if (existing == null) {
          await txn.insert('learning_item', {
            'external_id': change.key,
            ...values,
            'created_at': _text(data, 'createdAt') ?? now,
          });
        } else {
          await txn.update(
            'learning_item',
            values,
            where: 'id = ?',
            whereArgs: [existing['id']],
          );
          final oldPlan = existing['plan_id'] as int;
          final oldParent = existing['parent_id'] as int?;
          parents['$oldPlan/$oldParent'] = (oldPlan, oldParent);
        }
        parents['${plan['id']}/$newParentId'] = (
          plan['id'] as int,
          newParentId,
        );
        return null;
      case 'note':
        final item = await _first(
          txn,
          'SELECT id FROM learning_item WHERE external_id = ?',
          [change.key],
        );
        if (item == null) return change.deleted ? null : 'ITEM_DELETED';
        final itemId = item['id'] as int;
        if (change.deleted) {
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
          return null;
        }
        final content = _text(data, 'content');
        final format = _text(data, 'format');
        if (content == null || format == null) return 'INVALID';
        if (format != 'HTML' && format != 'MARKDOWN') return 'INVALID';
        await txn.insert('item_note', {
          'item_id': itemId,
          'content': content,
          'format': format,
          'updated_at': _text(data, 'updatedAt') ?? now,
        }, conflictAlgorithm: ConflictAlgorithm.replace);
        await database.syncFlashcardsFromNote(
          txn,
          itemId,
          content,
          format,
          now,
        );
        return null;
      case 'link':
        if (change.deleted) {
          await txn.delete(
            'item_link',
            where: 'external_id = ?',
            whereArgs: [change.key],
          );
          return null;
        }
        final item = await _first(
          txn,
          'SELECT id FROM learning_item WHERE external_id = ?',
          [_text(data, 'itemKey')],
        );
        final url = _text(data, 'url');
        if (item == null) return 'ITEM_DELETED';
        if (url == null || url.isEmpty) return 'INVALID';
        await txn.insert('item_link', {
          'external_id': change.key,
          'item_id': item['id'],
          'url': url,
          'title': _text(data, 'title'),
          'display_order': data?['displayOrder'] is int
              ? data!['displayOrder']
              : 0,
          'created_at': _text(data, 'createdAt') ?? now,
        }, conflictAlgorithm: ConflictAlgorithm.replace);
        return null;
      case 'timeLog':
        if (change.deleted) {
          await txn.delete(
            'time_log',
            where: 'external_id = ?',
            whereArgs: [change.key],
          );
          return null;
        }
        final item = await _first(
          txn,
          'SELECT id FROM learning_item WHERE external_id = ?',
          [_text(data, 'itemKey')],
        );
        final minutes = data?['minutes'];
        final loggedAt = _text(data, 'loggedAt');
        if (item == null) return 'ITEM_DELETED';
        if (minutes is! int ||
            minutes < 1 ||
            minutes > 1440 ||
            loggedAt == null) {
          return 'INVALID';
        }
        await txn.insert('time_log', {
          'external_id': change.key,
          'item_id': item['id'],
          'minutes': minutes,
          'logged_at': loggedAt,
        }, conflictAlgorithm: ConflictAlgorithm.replace);
        return null;
      case 'itemTag':
        final split = _split(change.key);
        final item = await _first(
          txn,
          'SELECT id FROM learning_item WHERE external_id = ?',
          [split[0]],
        );
        if (item == null) return change.deleted ? null : 'ITEM_DELETED';
        final itemId = item['id'] as int;
        if (change.deleted) {
          await txn.rawDelete(
            '''
            DELETE FROM item_tag WHERE item_id = ? AND tag_id IN
              (SELECT id FROM tag WHERE lower(name) = ?)
          ''',
            [itemId, split[1]],
          );
          return null;
        }
        final name = _text(data, 'tagName')?.trim();
        if (name == null || name.isEmpty) return 'INVALID';
        await txn.insert('tag', {
          'name': name,
        }, conflictAlgorithm: ConflictAlgorithm.ignore);
        final tag = await _first(
          txn,
          'SELECT id FROM tag WHERE name = ? COLLATE NOCASE',
          [name],
        );
        await txn.insert('item_tag', {
          'item_id': itemId,
          'tag_id': tag!['id'],
        }, conflictAlgorithm: ConflictAlgorithm.ignore);
        return null;
      case 'review':
        final item = await _first(
          txn,
          'SELECT id FROM learning_item WHERE external_id = ?',
          [change.key],
        );
        if (item == null) return change.deleted ? null : 'ITEM_DELETED';
        if (change.deleted) {
          await txn.delete(
            'item_review',
            where: 'item_id = ?',
            whereArgs: [item['id']],
          );
          return null;
        }
        final stage = data?['stage'];
        final due = _text(data, 'dueOn');
        if (stage is! int || stage < 0 || due == null) return 'INVALID';
        await txn.insert('item_review', {
          'item_id': item['id'],
          'stage': stage,
          'due_on': due,
          'last_reviewed_at': _text(data, 'lastReviewedAt'),
        }, conflictAlgorithm: ConflictAlgorithm.replace);
        return null;
      case 'confidence':
        final item = await _first(
          txn,
          'SELECT id FROM learning_item WHERE external_id = ?',
          [change.key],
        );
        if (item == null) return change.deleted ? null : 'ITEM_DELETED';
        if (change.deleted) {
          await txn.delete(
            'item_confidence',
            where: 'item_id = ?',
            whereArgs: [item['id']],
          );
          return null;
        }
        final level = data?['level'];
        final ratedAt = _text(data, 'ratedAt');
        if (level is! int || level < 1 || level > 5 || ratedAt == null) {
          return 'INVALID';
        }
        await txn.insert('item_confidence', {
          'item_id': item['id'],
          'level': level,
          'rated_at': ratedAt,
        }, conflictAlgorithm: ConflictAlgorithm.replace);
        return null;
      case 'flashcard':
        if (change.deleted) return null;
        final split = _split(change.key);
        final item = await _first(
          txn,
          'SELECT id FROM learning_item WHERE external_id = ?',
          [split[0]],
        );
        final stage = data?['stage'];
        final due = _text(data, 'dueOn');
        if (item == null) return 'ITEM_DELETED';
        if (stage is! int || stage < 0 || due == null) return 'INVALID';
        final count = await txn.update(
          'flashcard',
          {
            'stage': stage,
            'due_on': due,
            'last_reviewed_at': _text(data, 'lastReviewedAt'),
          },
          where: 'item_id = ? AND card_key = ?',
          whereArgs: [item['id'], split[1]],
        );
        return count == 0 ? 'CARD_NOT_FOUND' : null;
      default:
        return 'INVALID';
    }
  }

  Future<Map<String, Object?>?> _first(
    DatabaseExecutor db,
    String sql,
    List<Object?> args,
  ) async {
    final rows = await db.rawQuery(sql, args);
    return rows.isEmpty ? null : rows.first;
  }

  Future<String> _freePlanName(
    DatabaseExecutor txn,
    String name,
    String key,
  ) async {
    var candidate = name;
    var suffix = 2;
    while (await _first(
          txn,
          'SELECT id FROM learning_plan WHERE name = ? COLLATE NOCASE AND external_id <> ?',
          [candidate, key],
        ) !=
        null) {
      candidate = '$name ($suffix)';
      suffix++;
    }
    return candidate;
  }

  Future<void> _setMeta(DatabaseExecutor executor, String key, String value) =>
      executor.insert('app_meta', {
        'key': key,
        'value': value,
      }, conflictAlgorithm: ConflictAlgorithm.replace);

  static String? _text(Map<String, Object?>? data, String field) {
    final value = data?[field];
    return value == null
        ? null
        : value is String
        ? value
        : null;
  }

  static List<String> _split(String key) {
    final index = key.indexOf('|');
    if (index <= 0 || index == key.length - 1) {
      throw const SyncException('The desktop sent an invalid sync key.');
    }
    return [key.substring(0, index), key.substring(index + 1)];
  }
}
