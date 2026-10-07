import '../../auth/data/auth_remote_data_source.dart';
import 'chat_models.dart';

class ChatRemoteDataSource {
  const ChatRemoteDataSource(this._api);

  final AuthRemoteDataSource _api;

  Future<ChatReply> send(String message) async {
    final data = await _api.post('/api/v1/chat', data: {'message': message});
    return ChatReply.fromJson(Map<String, dynamic>.from(data as Map));
  }
}
