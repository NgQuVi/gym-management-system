import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../../app/app.dart';
import '../pages/chat_page.dart';

class FloatingChatWidget extends ConsumerWidget {
  const FloatingChatWidget({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return Positioned(
      left: 20,
      bottom: 90, // Positioned above the BottomNavigationBar
      child: Material(
        color: Colors.transparent,
        child: InkWell(
          borderRadius: BorderRadius.circular(35),
          onTap: () {
            if (globalNavigatorKey.currentContext == null) return;
            showModalBottomSheet(
              context: globalNavigatorKey.currentContext!,
              isScrollControlled: true,
              useSafeArea: true,
              backgroundColor: Colors.transparent,
              builder: (ctx) => Padding(
                padding: EdgeInsets.only(
                  top: MediaQuery.of(ctx).padding.top + 20,
                ),
                child: const ClipRRect(
                  borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
                  child: ChatPage(),
                ),
              ),
            );
          },
          child: Container(
            width: 60,
            height: 60,
            decoration: BoxDecoration(
              color: Colors.white,
              shape: BoxShape.circle,
              boxShadow: [
                BoxShadow(
                  color: Colors.black.withOpacity(0.15),
                  blurRadius: 10,
                  offset: const Offset(0, 4),
                )
              ],
              border: Border.all(color: const Color(0xFF0878FF), width: 2),
            ),
            child: const Center(
              child: Text(
                '🤖',
                style: TextStyle(fontSize: 32),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
