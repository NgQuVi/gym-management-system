class ChatMessage {
  final String text;
  final bool isUser;
  final String? routeKey;
  final String? actionLabel;

  ChatMessage({
    required this.text,
    required this.isUser,
    this.routeKey,
    this.actionLabel,
  });
}
