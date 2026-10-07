import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../auth/presentation/providers/auth_provider.dart';
import '../../../membership/data/models/membership_package_model.dart';
import '../../data/chat_models.dart';
import '../../data/chat_remote_datasource.dart';

class ChatState {
  const ChatState({
    this.messages = const [
      ChatMessage(
        text: 'Chào bạn! Mình có thể tư vấn gói tập và thông tin PulseFit.',
        isMine: false,
      ),
    ],
    this.questions = const [
      'Các gói tập hiện có là gì?',
      'Gói nào có PT?',
      'Gói nào phù hợp người mới?',
    ],
    this.packages = const [],
    this.isSending = false,
  });

  final List<ChatMessage> messages;
  final List<String> questions;
  final List<MembershipPackageModel> packages;
  final bool isSending;

  ChatState copyWith({
    List<ChatMessage>? messages,
    List<String>? questions,
    List<MembershipPackageModel>? packages,
    bool? isSending,
  }) => ChatState(
    messages: messages ?? this.messages,
    questions: questions ?? this.questions,
    packages: packages ?? this.packages,
    isSending: isSending ?? this.isSending,
  );
}

final chatRemoteDataSourceProvider = Provider<ChatRemoteDataSource>(
  (ref) => ChatRemoteDataSource(ref.watch(authRemoteDataSourceProvider)),
);

final chatProvider = NotifierProvider<ChatController, ChatState>(
  ChatController.new,
);

class ChatController extends Notifier<ChatState> {
  @override
  ChatState build() => const ChatState();

  Future<void> send(String rawMessage) async {
    final message = rawMessage.trim();
    if (message.isEmpty || state.isSending) return;
    state = state.copyWith(
      messages: [...state.messages, ChatMessage(text: message, isMine: true)],
      packages: const [],
      isSending: true,
    );
    try {
      final reply = await ref.read(chatRemoteDataSourceProvider).send(message);
      state = state.copyWith(
        messages: [...state.messages, ChatMessage(text: reply.answer, isMine: false)],
        questions: reply.suggestedQuestions,
        packages: reply.suggestedPackages,
        isSending: false,
      );
    } catch (error) {
      state = state.copyWith(
        messages: [
          ...state.messages,
          ChatMessage(
            text: _friendlyError(error),
            isMine: false,
          ),
        ],
        isSending: false,
      );
    }
  }

  String _friendlyError(Object error) {
    if (error is DioException) {
      switch (error.response?.statusCode) {
        case 401:
          return 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.';
        case 403:
          return 'Tài khoản của bạn chưa có quyền sử dụng trợ lý.';
        case 404:
          return 'Máy chủ chưa có chức năng chat. Hãy khởi động lại backend rồi thử lại.';
        case 400:
          return 'Câu hỏi chưa hợp lệ. Vui lòng thử lại.';
      }
      if (error.type == DioExceptionType.connectionError ||
          error.type == DioExceptionType.connectionTimeout ||
          error.type == DioExceptionType.receiveTimeout) {
        return 'Không thể kết nối máy chủ. Hãy kiểm tra backend và địa chỉ API.';
      }
    }
    return 'Trợ lý tạm thời không phản hồi. Vui lòng thử lại sau.';
  }
}
