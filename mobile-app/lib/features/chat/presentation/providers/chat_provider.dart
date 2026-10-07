import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:dio/dio.dart';
import '../../data/models/chat_message.dart';
import '../../../auth/presentation/providers/auth_provider.dart';

class ChatState {
  final List<ChatMessage> messages;
  final bool isLoading;
  final String? error;

  ChatState({
    this.messages = const [],
    this.isLoading = false,
    this.error,
  });

  ChatState copyWith({
    List<ChatMessage>? messages,
    bool? isLoading,
    String? error,
  }) {
    return ChatState(
      messages: messages ?? this.messages,
      isLoading: isLoading ?? this.isLoading,
      error: error,
    );
  }
}

class ChatNotifier extends Notifier<ChatState> {
  @override
  ChatState build() {
    return ChatState(
      messages: [
        ChatMessage(
          text: 'Xin chào! Tôi là trợ lý AI của phòng Gym. Tôi có thể giúp gì cho bạn hôm nay?',
          isUser: false,
        ),
      ],
    );
  }

  Future<void> sendMessage(String text) async {
    if (text.trim().isEmpty) return;

    // Add user message
    final userMessage = ChatMessage(text: text, isUser: true);
    state = state.copyWith(
      messages: [userMessage, ...state.messages],
      isLoading: true,
      error: null,
    );

    try {
      final dio = ref.read(authRemoteDataSourceProvider);
      
      final response = await dio.post(
        '/api/v1/chat',
        data: {'message': text},
        options: Options(receiveTimeout: const Duration(seconds: 30)),
      );

      final replyText = response['reply'] as String;
      
      final botMessage = ChatMessage(text: replyText, isUser: false);
      
      state = state.copyWith(
        messages: [botMessage, ...state.messages],
        isLoading: false,
      );
    } on DioException catch (e) {
      String errMsg = 'Lỗi kết nối đến server.';
      if (e.response != null && e.response?.data is Map) {
        errMsg = (e.response?.data['message'] ?? errMsg).toString();
      }
      state = state.copyWith(
        isLoading: false,
        error: errMsg,
      );
    } catch (e) {
      state = state.copyWith(
        isLoading: false,
        error: 'Đã xảy ra lỗi không xác định.',
      );
    }
  }
}

final chatProvider = NotifierProvider.autoDispose<ChatNotifier, ChatState>(() {
  return ChatNotifier();
});
