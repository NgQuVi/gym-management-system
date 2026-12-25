import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:flutter_secure_storage/test/test_flutter_secure_storage_platform.dart';
import 'package:flutter_secure_storage_platform_interface/flutter_secure_storage_platform_interface.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/core/config/app_config.dart';
import 'package:gym_mobile/features/auth/data/auth_remote_data_source.dart';
import 'package:gym_mobile/features/auth/data/auth_repository.dart';
import 'package:gym_mobile/features/auth/data/auth_token_storage.dart';
import 'package:gym_mobile/features/auth/domain/auth_session.dart';
import 'package:gym_mobile/features/auth/domain/auth_user.dart';

const _session = AuthSession(
  accessToken: 'access-token',
  refreshToken: 'refresh-token',
  mustChangePassword: false,
  user: AuthUser(
    id: 'trainer-id',
    fullName: 'PT Test',
    phone: '0900000001',
    email: 'pt@test.local',
    role: UserRole.trainer,
  ),
);

class _Remote extends AuthRemoteDataSource {
  _Remote(super.storage);

  @override
  Future<AuthSession> login(String phone, String password) async => _session;
}

class _MemberRemote extends AuthRemoteDataSource {
  _MemberRemote(super.storage);

  @override
  Future<AuthSession> login(String phone, String password) async =>
      const AuthSession(
        accessToken: 'member-access',
        refreshToken: 'member-refresh',
        mustChangePassword: false,
        user: AuthUser(
          id: 'member-id',
          fullName: 'Hội viên',
          phone: '0900000002',
          email: 'member@test.local',
          role: UserRole.member,
        ),
      );
}

class _Storage extends AuthTokenStorage {
  _Storage({this.fail = false}) : super(const FlutterSecureStorage());

  final bool fail;
  AuthSession? saved;

  @override
  Future<void> save(AuthSession session) async {
    if (fail) throw StateError('Secure Storage unavailable');
    saved = session;
  }
}

class _FailingPlatform extends TestFlutterSecureStoragePlatform {
  _FailingPlatform(super.data);

  @override
  Future<void> write({
    required String key,
    required String value,
    required Map<String, String> options,
  }) async {
    if (key == AuthTokenStorage.refreshTokenKey) {
      throw StateError('Secure Storage unavailable');
    }
    await super.write(key: key, value: value, options: options);
  }
}

void main() {
  test('PT login succeeds after the token is stored', () async {
    final storage = _Storage();
    final repository = AuthRepository(_Remote(storage), storage);

    expect(await repository.login('0900000001', 'password'), same(_session));
    expect(storage.saved, same(_session));
  });

  test('PT login does not succeed if token storage fails', () async {
    final storage = _Storage(fail: true);
    final repository = AuthRepository(_Remote(storage), storage);

    await expectLater(
      repository.login('0900000001', 'password'),
      throwsA(isA<StateError>()),
    );
    expect(storage.saved, isNull);
  });

  test('PT build rejects member session before saving it', () async {
    final storage = _Storage();
    final repository = AuthRepository(_MemberRemote(storage), storage);

    await expectLater(
      repository.login('0900000002', 'password'),
      throwsA(isA<StateError>()),
    );
    expect(storage.saved, isNull);
  }, skip: !AppConfig.trainerOnly);

  test('failed secure write clears partial tokens and memory cache', () async {
    final platform = _FailingPlatform({});
    FlutterSecureStoragePlatform.instance = platform;
    addTearDown(() => FlutterSecureStorage.setMockInitialValues({}));
    final storage = AuthTokenStorage(const FlutterSecureStorage());

    await expectLater(storage.save(_session), throwsA(isA<StateError>()));
    expect(await storage.readAccessToken(), isNull);
    expect(platform.data, isEmpty);
  });
}
