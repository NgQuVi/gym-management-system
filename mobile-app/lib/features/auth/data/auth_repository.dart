import '../../../core/config/app_config.dart';
import '../domain/auth_user.dart';
import '../domain/auth_session.dart';
import 'auth_remote_data_source.dart';
import 'auth_token_storage.dart';

class AuthRepository {
  const AuthRepository(this._remote, this._storage);

  final AuthRemoteDataSource _remote;
  final AuthTokenStorage _storage;

  Future<AuthSession> login(String phone, String password) async {
    final session = await _remote.login(phone, password);
    if (AppConfig.trainerOnly && session.user.role != UserRole.trainer) {
      throw StateError('Ứng dụng PT chỉ dành cho huấn luyện viên');
    }
    await _storage.save(session);
    return session;
  }

  Future<AuthSession?> restoreSession() async {
    try {
      final session = await _storage.read().timeout(const Duration(seconds: 3));
      if (AppConfig.trainerOnly &&
          session != null &&
          session.user.role != UserRole.trainer) {
        await _storage.clear();
        return null;
      }
      return session;
    } catch (_) {
      // A stale/corrupt browser storage entry must never keep the splash
      // screen spinning indefinitely. Fall back to a clean login quickly.
      try {
        await _storage.clear().timeout(const Duration(seconds: 1));
      } catch (_) {
        // The login screen can still be shown when browser storage is blocked.
      }
      return null;
    }
  }

  Future<void> changePassword({
    required String newPassword,
    required String confirmPassword,
  }) async {
    await _remote.changePassword(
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

  Future<void> logout() async {
    final refreshToken = await _storage.readRefreshToken();
    if (refreshToken != null) {
      try {
        await _remote.logout(refreshToken);
      } catch (_) {
        // Đăng xuất cục bộ vẫn phải thành công khi máy chủ tạm thời không phản hồi.
      }
    }
    await _storage.clear();
  }
}
