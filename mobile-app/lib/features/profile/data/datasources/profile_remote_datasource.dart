import 'package:dio/dio.dart';
import '../../../../core/config/app_config.dart';
import '../../../auth/data/auth_token_storage.dart';
import '../models/member_profile_model.dart';

class ProfileRemoteDataSource {
  final AuthTokenStorage _storage;
  late final Dio _dio = Dio(BaseOptions(baseUrl: AppConfig.apiBaseUrl));

  ProfileRemoteDataSource(this._storage) {
    _dio.interceptors.add(
      InterceptorsWrapper(
        onRequest: (options, handler) async {
          final token = await _storage.readAccessToken();
          if (token != null) {
            options.headers['Authorization'] = 'Bearer $token';
          }
          return handler.next(options);
        },
      ),
    );
  }

  Future<MemberProfileModel> getMyProfile() async {
    try {
      final response = await _dio.get('/api/v1/members/me');
      return MemberProfileModel.fromJson(response.data);
    } catch (e) {
      throw Exception('Failed to load profile');
    }
  }
}
