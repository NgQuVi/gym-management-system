import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'profile_provider.dart';

final qrCodeProvider =
    AsyncNotifierProvider.autoDispose<QRCodeNotifier, Map<String, dynamic>>(
      QRCodeNotifier.new,
    );

class QRCodeNotifier extends AsyncNotifier<Map<String, dynamic>> {
  @override
  Future<Map<String, dynamic>> build() => _generate();

  Future<Map<String, dynamic>> _generate() async {
    final repository = ref.read(profileRepositoryProvider);
    return repository.generateQRCode();
  }

  Future<void> refresh() async {
    state = const AsyncLoading();
    try {
      final qrData = await _generate();
      state = AsyncData(qrData);
    } catch (e, st) {
      state = AsyncError(e, st);
    }
  }
}
