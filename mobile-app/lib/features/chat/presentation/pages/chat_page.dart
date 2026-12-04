import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../../core/theme/app_theme.dart';
import '../../../auth/presentation/providers/auth_provider.dart';
import '../../../membership/presentation/pages/membership_packages_page.dart';
import '../../../gym/presentation/pages/member_trainers_page.dart';
import '../../../gym/presentation/pages/member_appointments_page.dart';
import '../../../gym/presentation/pages/notifications_page.dart';
import '../../../membership/presentation/pages/membership_hold_request_page.dart';
import '../../../profile/presentation/pages/profile_page.dart';
import '../../../profile/presentation/pages/workout_history_page.dart';
import '../../../profile/presentation/pages/inbody_history_page.dart';
import '../../../profile/presentation/widgets/check_in_qr_dialog.dart';
import '../../data/models/chat_message.dart';
import 'public_packages_page.dart';
import '../providers/chat_provider.dart';

class ChatPage extends ConsumerStatefulWidget {
  const ChatPage({super.key});

  @override
  ConsumerState<ChatPage> createState() => _ChatPageState();
}

class _ChatPageState extends ConsumerState<ChatPage> {
  final TextEditingController _textController = TextEditingController();

  void _handleSubmitted(String text) {
    if (text.trim().isEmpty) return;
    _textController.clear();
    ref.read(chatProvider.notifier).sendMessage(text);
  }

  void _openAction(String key) {
    final loggedIn = ref.read(authProvider).value?.isAuthenticated ?? false;
    if (key == 'LOGIN') { Navigator.of(context).pop(); return; }
    if (!loggedIn && key != 'VIEW_PACKAGES') return;
    if (!loggedIn && key == 'VIEW_PACKAGES') {
      Navigator.of(context).push(MaterialPageRoute(builder: (_) => const PublicPackagesPage()));
      return;
    }
    if (key == 'MY_QR') { showDialog(context: context, builder: (_) => const CheckInQRDialog()); return; }
    final Widget? page = switch (key) {
      'VIEW_PACKAGES' || 'MY_PACKAGE' => const MembershipPackagesPage(),
      'TRAINERS' => const MemberTrainersPage(),
      'MY_BOOKINGS' => Scaffold(
        appBar: AppBar(title: const Text('Lịch hẹn')),
        body: const SafeArea(child: MemberAppointmentsPage(showHeading: false)),
      ),
      'HOLD_REQUEST' => const MembershipHoldRequestPage(),
      'NOTIFICATIONS' => const NotificationsPage(),
      'PROFILE' => const ProfilePage(),
      'WORKOUT_HISTORY' => const WorkoutHistoryPage(),
      'BODY_HISTORY' => const InBodyHistoryPage(),
      _ => null,
    };
    if (page != null) Navigator.of(context).push(MaterialPageRoute(builder: (_) => page));
  }

  @override
  void dispose() {
    _textController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final chatState = ref.watch(chatProvider);

    return Scaffold(
      appBar: AppBar(
        title: const Text('Trợ lý hỗ trợ sử dụng ứng dụng'),
        backgroundColor: Colors.white,
        surfaceTintColor: Colors.transparent,
      ),
      body: Column(
        children: [
          if (chatState.error != null)
            Container(
              padding: const EdgeInsets.all(8),
              color: Colors.red.shade100,
              width: double.infinity,
              child: Text(
                chatState.error!,
                style: TextStyle(color: Colors.red.shade900),
                textAlign: TextAlign.center,
              ),
            ),
          Expanded(
            child: ListView.builder(
              padding: const EdgeInsets.all(16.0),
              reverse: true, // Show newest messages at the bottom
              itemCount: chatState.messages.length,
              itemBuilder: (context, index) {
                final message = chatState.messages[index];
                return _buildMessageBubble(message);
              },
            ),
          ),
          if (chatState.isLoading)
            const Padding(
              padding: EdgeInsets.symmetric(vertical: 8.0),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  SizedBox(
                    width: 16,
                    height: 16,
                    child: CircularProgressIndicator(strokeWidth: 2, color: AppTheme.primary),
                  ),
                  SizedBox(width: 8),
                  Text('Trợ lý đang suy nghĩ...', style: TextStyle(color: Colors.grey)),
                ],
              ),
            ),
          if (chatState.error != null)
            TextButton(onPressed: () {
              final last = chatState.messages.where((m) => m.isUser).firstOrNull;
              if (last != null) ref.read(chatProvider.notifier).sendMessage(last.text);
            }, child: const Text('Thử lại')),
          if (chatState.messages.length == 1)
            SizedBox(
              height: 48,
              child: ListView(
                scrollDirection: Axis.horizontal,
                padding: const EdgeInsets.symmetric(horizontal: 12),
                children: (ref.watch(authProvider).value?.isAuthenticated ?? false
                        ? const [
                            'Ứng dụng có chức năng gì?',
                            'Cách đặt lịch PT?',
                            'Gói tập của tôi ở đâu?',
                            'Mã QR hết hạn thì sao?',
                          ]
                        : const [
                            'Có những gói tập nào?',
                            'Gói nào phù hợp người mới?',
                            'Làm sao đăng ký tài khoản?',
                            'Ứng dụng có chức năng gì?',
                          ])
                    .map((question) => Padding(
                          padding: const EdgeInsets.only(right: 8),
                          child: ActionChip(
                            label: Text(question),
                            onPressed: () => _handleSubmitted(question),
                          ),
                        ))
                    .toList(),
              ),
            ),
          Container(
            decoration: BoxDecoration(
              color: Colors.white,
              boxShadow: [
                BoxShadow(
                  color: Colors.black.withValues(alpha: 0.05),
                  offset: const Offset(0, -2),
                  blurRadius: 10,
                ),
              ],
            ),
            child: _buildTextComposer(),
          ),
        ],
      ),
    );
  }

  Widget _buildMessageBubble(ChatMessage message) {
    final text = message.text;
    final isUser = message.isUser;
    return Container(
      margin: const EdgeInsets.symmetric(vertical: 8.0),
      child: Row(
        mainAxisAlignment:
            isUser ? MainAxisAlignment.end : MainAxisAlignment.start,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          if (!isUser)
            Container(
              margin: const EdgeInsets.only(right: 12.0),
              child: const CircleAvatar(
                backgroundColor: AppTheme.primary,
                child: Icon(Icons.smart_toy, color: Colors.white, size: 20),
              ),
            ),
          Flexible(
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 16.0, vertical: 12.0),
              decoration: BoxDecoration(
                color: isUser ? AppTheme.primary : const Color(0xFFF4F5F7),
                borderRadius: BorderRadius.only(
                  topLeft: const Radius.circular(16),
                  topRight: const Radius.circular(16),
                  bottomLeft: Radius.circular(isUser ? 16 : 0),
                  bottomRight: Radius.circular(isUser ? 0 : 16),
                ),
              ),
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(text, style: TextStyle(color: isUser ? Colors.white : const Color(0xFF202638), fontSize: 15)),
                if (message.routeKey != null) TextButton(onPressed: () => _openAction(message.routeKey!), child: Text(message.actionLabel ?? 'Mở màn hình tương ứng')),
              ]),
            ),
          ),
          if (isUser)
            Container(
              margin: const EdgeInsets.only(left: 12.0),
              child: const CircleAvatar(
                backgroundColor: Color(0xFF4D5365),
                child: Icon(Icons.person, color: Colors.white, size: 20),
              ),
            ),
        ],
      ),
    );
  }

  Widget _buildTextComposer() {
    return IconTheme(
      data: const IconThemeData(color: AppTheme.primary),
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: 12.0, vertical: 8.0),
        child: Row(
          children: [
            Expanded(
              child: TextField(
                controller: _textController,
                textCapitalization: TextCapitalization.sentences,
                keyboardType: TextInputType.multiline,
                maxLines: null, // Allow wrapping
                decoration: InputDecoration(
                  hintText: 'Nhắn tin cho trợ lý...',
                  border: OutlineInputBorder(
                    borderRadius: BorderRadius.circular(24.0),
                    borderSide: BorderSide.none,
                  ),
                  filled: true,
                  fillColor: const Color(0xFFF4F5F7),
                  contentPadding: const EdgeInsets.symmetric(horizontal: 20, vertical: 10),
                ),
                onSubmitted: _handleSubmitted,
              ),
            ),
            const SizedBox(width: 8),
            Container(
              decoration: const BoxDecoration(
                color: AppTheme.primary,
                shape: BoxShape.circle,
              ),
              child: IconButton(
                icon: const Icon(Icons.send, color: Colors.white),
                onPressed: () => _handleSubmitted(_textController.text),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
