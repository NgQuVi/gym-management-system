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

class ChatContextNotifier extends Notifier<String> {
  @override
  String build() => 'Trang chủ (Dashboard)';

  void setContext(String context) {
    state = context;
  }
}

final chatContextProvider = NotifierProvider<ChatContextNotifier, String>(() {
  return ChatContextNotifier();
});

class ChatNotifier extends Notifier<ChatState> {
  @override
  ChatState build() {
    final isAuthenticated = ref.watch(
      authProvider.select((auth) => auth.value?.isAuthenticated ?? false),
    );
    return ChatState(
      messages: [
        ChatMessage(
          text: isAuthenticated
              ? 'Xin chào! Bạn có thể hỏi mình về gói tập, lịch PT, mã QR và các chức năng của ứng dụng.'
              : 'Xin chào! Mình có thể giúp bạn tìm hiểu và chọn gói tập phù hợp.',
          isUser: false,
        ),
      ],
    );
  }

  Future<void> sendMessage(String text) async {
    if (text.trim().isEmpty || state.isLoading) return;

    // Add user message
    final userMessage = ChatMessage(text: text, isUser: true);
    state = state.copyWith(
      messages: [userMessage, ...state.messages],
      isLoading: true,
      error: null,
    );

    try {
      final dio = ref.read(authRemoteDataSourceProvider);
      
      // Build history. The state.messages is reversed (newest first), so we need to reverse it back for API
      // Also we skip the very first message which is just added, and the initial greeting.
      final auth = ref.read(authProvider).value;
      final isAuthenticated = auth?.isAuthenticated ?? false;
      final history = state.messages.skip(1).take(6).toList().reversed
          .map((m) => {'role': m.isUser ? 'user' : 'model', 'text': m.text})
          .toList();

      final responseData = await dio.post(
        '/api/v1/chatbot/messages',
        data: {
          'message': text.trim(),
          'history': history,
        },
        options: Options(
          receiveTimeout: const Duration(seconds: 60),
          extra: isAuthenticated ? null : {'skipAuth': true},
        ),
      );

      final replyText = responseData['answer'] as String;
      final actions = responseData['actions'] as List? ?? [];
      final firstAction = actions.isEmpty ? null : actions.first as Map;
      
      final botMessage = ChatMessage(text: replyText, isUser: false,
        routeKey: firstAction?['routeKey'] as String?,
        actionLabel: firstAction?['label'] as String?);
      
      state = state.copyWith(
        messages: [botMessage, ...state.messages],
        isLoading: false,
      );
      
    } on DioException catch (e) {
      String errMsg = 'Lỗi kết nối đến server.';
      if (e.response?.statusCode == 401) errMsg = 'Vui lòng đăng nhập lại.';
      if (e.response?.statusCode == 429) errMsg = 'Bạn gửi quá nhanh. Vui lòng thử lại sau.';
      if (e.type == DioExceptionType.connectionTimeout || e.type == DioExceptionType.receiveTimeout) errMsg = 'Kết nối quá thời gian. Vui lòng thử lại.';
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
