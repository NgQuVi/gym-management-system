import 'package:flutter/material.dart';

import '../pages/chat_page.dart';

class ChatEntryButton extends StatelessWidget {
  const ChatEntryButton({super.key});

  @override
  Widget build(BuildContext context) {
    return OutlinedButton.icon(
      onPressed: () =>
          Navigator.of(context)
              .push(MaterialPageRoute<void>(builder: (_) => const ChatPage())),
      icon: const Icon(Icons.chat_bubble_outline_rounded, size: 17),
      label: const Text('Hỏi về gói tập'),
      style: OutlinedButton.styleFrom(
        minimumSize: const Size(0, 36),
        padding: const EdgeInsets.symmetric(horizontal: 12),
        textStyle: const TextStyle(fontSize: 13, fontWeight: FontWeight.w600),
        side: const BorderSide(color: Color(0xFFBED1FF)),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(18)),
      ),
    );
  }
}
