import '../datasources/profile_remote_datasource.dart';
import '../models/member_profile_model.dart';

class ProfileRepository {
  final ProfileRemoteDataSource _remoteDataSource;

  ProfileRepository(this._remoteDataSource);

  Future<MemberProfileModel> getMyProfile() {
    return _remoteDataSource.getMyProfile();
  }

  Future<Map<String, dynamic>> generateQRCode() {
    return _remoteDataSource.generateQRCode();
  }
}
