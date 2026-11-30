import 'dart:convert';
import 'dart:io';

import 'package:flutter_test/flutter_test.dart';
import 'package:learning_tracker_flutter/data/app_database.dart';
import 'package:learning_tracker_flutter/data/sync_service.dart';
import 'package:sqflite_common_ffi/sqflite_ffi.dart';

void main() {
  setUpAll(() {
    sqfliteFfiInit();
    databaseFactory = databaseFactoryFfi;
  });

  group('SyncService pairing helpers', () {
    test('normalizes a bare LAN address and removes trailing slashes', () {
      expect(
        SyncService.normalizeUrl(' 192.168.1.20:38427/// '),
        'http://192.168.1.20:38427',
      );
    });

    test('keeps secure URLs and their port', () {
      expect(
        SyncService.normalizeUrl('https://tracker.local:8443/'),
        'https://tracker.local:8443',
      );
    });

    test('parses the desktop QR pairing payload', () {
      expect(
        SyncService.parsePairingCode(
          '{"url":"192.168.1.20:38427/","token":"abc123"}',
        ),
        {'url': 'http://192.168.1.20:38427', 'token': 'abc123'},
      );
    });

    test('rejects malformed pairing payloads', () {
      expect(SyncService.parsePairingCode('not json'), isNull);
      expect(
        SyncService.parsePairingCode('{"url":"host:123","token":""}'),
        isNull,
      );
    });

    test('rejects non-http sync addresses', () {
      expect(
        () => SyncService.normalizeUrl('ftp://tracker.local'),
        throwsA(isA<SyncException>()),
      );
    });

    test(
      'saves separately named networks and updates a saved address',
      () async {
        final database = AppDatabase(databasePath: inMemoryDatabasePath);
        await database.open();
        final server = await HttpServer.bind(InternetAddress.loopbackIPv4, 0);
        server.listen((request) async {
          request.response.headers.contentType = ContentType.json;
          request.response.write(
            jsonEncode({
              'app': 'learning-tracker',
              'protocol': SyncService.protocol,
              'epoch': 'test-epoch',
            }),
          );
          await request.response.close();
        });

        try {
          final service = SyncService(database);
          final homeUrl = 'http://127.0.0.1:${server.port}/home';
          final officeUrl = 'http://127.0.0.1:${server.port}/office';

          await service.pair(homeUrl, 'home-token', label: 'Home');
          await service.pair(officeUrl, 'office-token', label: 'Office');
          await service.pair(homeUrl, 'home-token', label: 'Home Wi-Fi');

          final saved = await service.savedConnections();
          expect(saved, hasLength(2));
          expect(saved.map((connection) => connection.label), [
            'Home Wi-Fi',
            'Office',
          ]);
          expect(saved.map((connection) => connection.url), [
            homeUrl,
            officeUrl,
          ]);
        } finally {
          await server.close(force: true);
          await database.close();
        }
      },
    );

    test('exposes an existing single pairing as a saved network', () async {
      final database = AppDatabase(databasePath: inMemoryDatabasePath);
      await database.open();
      try {
        await database.setMeta('sync_url', 'http://home.local:38427');
        await database.setMeta('sync_token', 'home-token');

        final saved = await SyncService(database).savedConnections();

        expect(saved, hasLength(1));
        expect(saved.single.label, isNull);
        expect(saved.single.url, 'http://home.local:38427');
        expect(saved.single.token, 'home-token');
      } finally {
        await database.close();
      }
    });
  });
}
