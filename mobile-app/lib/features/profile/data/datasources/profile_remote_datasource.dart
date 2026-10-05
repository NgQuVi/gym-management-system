import 'package:dio/dio.dart';
import '../../../auth/data/auth_remote_data_source.dart';
import '../models/member_profile_model.dart';

class ProfileRemoteDataSource {
  ProfileRemoteDataSource(this._api);

  final AuthRemoteDataSource _api;

  Future<MemberProfileModel> getMyProfile() async {
    final data = await _api.get('/api/v1/members/me');
    return MemberProfileModel.fromJson(
      Map<String, dynamic>.from(data as Map),
    );
  }

  Future<Map<String, dynamic>> generateQRCode() async {
    try {
      final data = await _api.get('/api/v1/members/me/qr-code');
      return Map<String, dynamic>.from(data as Map);
    } catch (e) {
      if (e is DioException && e.response?.data is Map) {
        final message = e.response!.data['message'];
        if (message != null) {
          throw Exception(message);
        }
      }
      throw Exception('Lỗi kết nối hoặc không có quyền tạo mã QR');
    }
  }

  Future<List<Map<String, dynamic>>> getWorkoutHistory() async {
    try {
      final response = await _api.get('/api/v1/members/me/check-ins');
      return (response as List).map((e) => Map<String, dynamic>.from(e as Map)).toList();
    } catch (e) {
      throw Exception('Lấy lịch sử tập luyện thất bại');
    }
  }

  Future<List<Map<String, dynamic>>> getInBodyHistory() async {
    try {
      final response = await _api.get('/api/v1/members/me/measurements');
      return (response as List).map((e) => Map<String, dynamic>.from(e as Map)).toList();
    } catch (e) {
      throw Exception('Lấy lịch sử InBody thất bại');
    }
  }

  Future<void> addInBodyMeasurement(Map<String, dynamic> request) async {
    try {
      await _api.post('/api/v1/members/me/measurements', data: request);
    } catch (e) {
      if (e is DioException && e.response?.data is Map) {
        final message = e.response!.data['message'];
        if (message != null) {
          throw Exception(message);
        }
      }
      throw Exception('Thêm chỉ số InBody thất bại');
    }
  }

  Future<void> cancelSubscription(String subscriptionId) async {
    try {
      await _api.post('/api/v1/members/me/subscriptions/$subscriptionId/cancel');
    } catch (e) {
      if (e is DioException && e.response?.data is Map) {
        final message = e.response!.data['message'];
        if (message != null) {
          throw Exception(message);
        }
      }
      throw Exception('Hủy gói tập thất bại');
    }
  }
}
