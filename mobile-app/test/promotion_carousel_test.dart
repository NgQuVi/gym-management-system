import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/features/auth/data/auth_remote_data_source.dart';
import 'package:gym_mobile/features/auth/data/auth_token_storage.dart';
import 'package:gym_mobile/features/auth/presentation/widgets/promotion_carousel.dart';
import 'package:gym_mobile/features/membership/data/datasources/membership_remote_datasource.dart';
import 'package:gym_mobile/features/membership/data/models/membership_package_model.dart';
import 'package:gym_mobile/features/membership/presentation/providers/membership_provider.dart';

class _OfflinePackages extends MembershipRemoteDataSource {
  _OfflinePackages()
    : super(
        AuthRemoteDataSource(AuthTokenStorage(const FlutterSecureStorage())),
      );

  int attempts = 0;

  @override
  Future<List<MembershipPackageModel>> getPublicPackages() async {
    attempts++;
    throw Exception('API unavailable');
  }
}

void main() {
  testWidgets('offline package carousel offers a manual retry', (tester) async {
    final packages = _OfflinePackages();
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          membershipRemoteDataSourceProvider.overrideWithValue(packages),
        ],
        child: const MaterialApp(home: Scaffold(body: PromotionCarousel())),
      ),
    );

    await tester.pumpAndSettle();
    expect(find.text('Tải lại các gói tập'), findsOneWidget);
    expect(packages.attempts, 1);

    await tester.tap(find.text('Tải lại các gói tập'));
    await tester.pumpAndSettle();
    expect(packages.attempts, 2);
    expect(find.text('Tải lại các gói tập'), findsOneWidget);
  });
}
