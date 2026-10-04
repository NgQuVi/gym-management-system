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
    final data = await _api.get('/api/v1/members/me/qr-code');
    return Map<String, dynamic>.from(data as Map);
  }
}
