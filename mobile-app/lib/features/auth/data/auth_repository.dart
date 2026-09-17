import '../domain/auth_session.dart';
import 'auth_remote_data_source.dart';
import 'auth_token_storage.dart';

class AuthRepository {
  const AuthRepository(this._remote, this._storage);

  final AuthRemoteDataSource _remote;
  final AuthTokenStorage _storage;

  Future<AuthSession> login(String phone, String password) async {
    final session = await _remote.login(phone, password);
    await _storage.save(session);
    return session;
  }

  Future<AuthSession?> restoreSession() => _storage.read();

  Future<void> changePassword({
    required String currentPassword,
    required String newPassword,
    required String confirmPassword,
  }) async {
    await _remote.changePassword(
      currentPassword: currentPassword,
      newPassword: newPassword,
      confirmPassword: confirmPassword,
    );
    await _storage.markPasswordChanged();
  }

  Future<void> logout() => _storage.clear();
}
