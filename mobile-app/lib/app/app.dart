import 'package:flutter/material.dart';
import 'package:flutter/gestures.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../core/theme/app_theme.dart';
import '../features/auth/presentation/pages/login_page.dart';
import '../features/auth/presentation/pages/change_password_page.dart';
import '../features/auth/presentation/providers/auth_provider.dart';
import '../features/chat/presentation/widgets/floating_chat_widget.dart';
import '../features/home/presentation/pages/home_page.dart';

final GlobalKey<NavigatorState> globalNavigatorKey = GlobalKey<NavigatorState>();

class GymManagementApp extends ConsumerWidget {
  const GymManagementApp({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) => MaterialApp(
    navigatorKey: globalNavigatorKey,
    debugShowCheckedModeBanner: false,
    title: 'PulseFit',
    theme: AppTheme.light,
    scrollBehavior: const MaterialScrollBehavior().copyWith(
      dragDevices: {
        PointerDeviceKind.touch,
        PointerDeviceKind.mouse,
        PointerDeviceKind.stylus,
        PointerDeviceKind.unknown,
      },
    ),
    builder: (context, child) {
      final user = ref.watch(authProvider).value?.session?.user;
      return Stack(
        children: [
          if (child != null) child,
          if (user != null) const FloatingChatWidget(),
        ],
      );
    },
    home: ref
        .watch(authProvider)
        .when(
          loading: () =>
              const Scaffold(body: Center(child: CircularProgressIndicator())),
          error: (_, _) => const LoginPage(),
          data: (auth) {
            if (!auth.isAuthenticated) return const LoginPage();
            if (auth.mustChangePassword) {
              return const ChangePasswordPage();
            }
            return const HomePage();
          },
        ),
  );
}
