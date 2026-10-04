import 'dart:async';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'profile_provider.dart';

final qrCodeProvider = AsyncNotifierProvider.autoDispose<QRCodeNotifier, Map<String, dynamic>>(
  QRCodeNotifier.new,
);

class QRCodeNotifier extends AsyncNotifier<Map<String, dynamic>> {
  Timer? _timer;

  @override
  FutureOr<Map<String, dynamic>> build() async {
    ref.onDispose(() {
      _timer?.cancel();
    });
    return _generate();
  }

  Future<Map<String, dynamic>> _generate() async {
    final repository = ref.read(profileRepositoryProvider);
    final qrData = await repository.generateQRCode();

    // Auto-refresh logic based on expiresAtTime
    _timer?.cancel();
    final expiresAtTime = qrData['expiresAtTime'] as int?;
    if (expiresAtTime != null) {
      final now = DateTime.now().millisecondsSinceEpoch;
      final timeToExpiry = expiresAtTime - now;
      // Refresh 2 seconds before it expires
      final waitTime = timeToExpiry - 2000;
      if (waitTime > 0) {
        _timer = Timer(Duration(milliseconds: waitTime), () {
          _refresh();
        });
      } else {
        _refresh();
      }
    }
    return qrData;
  }

  void _refresh() async {
    state = const AsyncLoading();
    try {
      final qrData = await _generate();
      state = AsyncData(qrData);
    } catch (e, st) {
      state = AsyncError(e, st);
    }
  }
}
