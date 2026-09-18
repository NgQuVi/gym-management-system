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

    // The password is already changed on the server at this point. A local
    // secure-storage failure must not keep the user trapped on this screen.
    // Clearing the cached session makes the next app start request a fresh
    // login, whose server response contains the correct password-change flag.
    try {
      await _storage.markPasswordChanged();
    } catch (_) {
      try {
        await _storage.clear();
      } catch (_) {
        // Keep the successful server result; the in-memory session is updated
        // by AuthController immediately after this method returns.
      }
    }
  }

  Future<void> logout() => _storage.clear();
}
