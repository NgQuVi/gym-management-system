import 'package:flutter/material.dart';

import '../widgets/login_form_card.dart';
import '../widgets/promotion_carousel.dart';
import '../../../chat/presentation/widgets/chat_entry_button.dart';

class LoginPage extends StatelessWidget {
  const LoginPage({super.key});

  @override
  Widget build(BuildContext context) => Scaffold(
    body: SafeArea(
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(17, 8, 17, 10),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Center(
              child: Image.asset(
                'assets/images/pulsefit-logo-centered.png',
                width: 174,
                height: 64,
                fit: BoxFit.contain,
              ),
            ),
            const SizedBox(height: 12),
            const PromotionCarousel(),
            const SizedBox(height: 10),
            const Align(
              alignment: Alignment.centerRight,
              child: ChatEntryButton(),
            ),
            const SizedBox(height: 12),
            const LoginFormCard(),
          ],
        ),
      ),
    ),
  );
}
