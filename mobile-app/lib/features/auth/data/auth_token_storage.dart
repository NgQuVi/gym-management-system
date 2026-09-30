import 'dart:convert';

import 'package:flutter_secure_storage/flutter_secure_storage.dart';

import '../domain/auth_session.dart';
import '../domain/auth_user.dart';

class AuthTokenStorage {
  AuthTokenStorage(this._storage);

  static const accessTokenKey = 'auth_access_token';
  static const refreshTokenKey = 'auth_refresh_token';
  static const userKey = 'auth_user';
  static const mustChangePasswordKey = 'auth_must_change_password';

  final FlutterSecureStorage _storage;

  Future<void> save(AuthSession session) async {
    await Future.wait([
      _storage.write(key: accessTokenKey, value: session.accessToken),
      _storage.write(key: refreshTokenKey, value: session.refreshToken),
      _storage.write(key: userKey, value: jsonEncode(session.user.toJson())),
      _storage.write(
        key: mustChangePasswordKey,
        value: session.mustChangePassword.toString(),
      ),
    ]);
  }

  Future<AuthSession?> read() async {
    final values = await Future.wait([
      _storage.read(key: accessTokenKey),
      _storage.read(key: refreshTokenKey),
      _storage.read(key: userKey),
      _storage.read(key: mustChangePasswordKey),
    ]);
    final accessToken = values[0];
    final refreshToken = values[1];
    final userJson = values[2];
    if (accessToken == null || refreshToken == null || userJson == null) {
      return null;
    }
    return AuthSession(
      accessToken: accessToken,
      refreshToken: refreshToken,
      mustChangePassword: values[3] == 'true',
      user: AuthUser.fromJson(jsonDecode(userJson) as Map<String, dynamic>),
    );
  }

  Future<String?> readAccessToken() => _storage.read(key: accessTokenKey);
  Future<String?> readRefreshToken() => _storage.read(key: refreshTokenKey);

  Future<void> updateTokens(String accessToken, String refreshToken) async {
    await Future.wait([
      _storage.write(key: accessTokenKey, value: accessToken),
      _storage.write(key: refreshTokenKey, value: refreshToken),
    ]);
  }

  Future<void> markPasswordChanged() =>
      _storage.write(key: mustChangePasswordKey, value: 'false');

  Future<void> clear() async {
    await Future.wait([
      _storage.delete(key: accessTokenKey),
      _storage.delete(key: refreshTokenKey),
      _storage.delete(key: userKey),
      _storage.delete(key: mustChangePasswordKey),
    ]);
  }
}
