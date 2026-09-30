import 'package:flutter/material.dart';

import '../widgets/login_form_card.dart';
import '../widgets/promotion_carousel.dart';

class LoginPage extends StatelessWidget {
  const LoginPage({super.key});

  @override
  Widget build(BuildContext context) => Scaffold(
    body: SafeArea(
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(17, 8, 17, 10),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Image.asset(
              'logo.png',
              width: 132,
              height: 56,
              alignment: Alignment.centerLeft,
              fit: BoxFit.contain,
            ),
            const SizedBox(height: 21),
            const PromotionCarousel(),
            const SizedBox(height: 20),
            const LoginFormCard(),
          ],
        ),
      ),
    ),
  );
}
