import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:qr_flutter/qr_flutter.dart';
import '../../../../core/theme/app_theme.dart';
import '../providers/qr_code_provider.dart';

class CheckInQRDialog extends ConsumerWidget {
  const CheckInQRDialog({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final qrCodeState = ref.watch(qrCodeProvider);

    return Dialog(
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
      backgroundColor: Colors.white,
      child: Padding(
        padding: const EdgeInsets.all(24.0),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.center,
          children: [
            const Text(
              'Mã Check-in / Check-out',
              style: TextStyle(
                fontSize: 20,
                fontWeight: FontWeight.w800,
                color: Color(0xFF202638),
              ),
            ),
            const SizedBox(height: 8),
            const Text(
              'Đưa mã QR này vào máy quét tại cửa xoay (Turnstile) để vào hoặc ra khỏi phòng tập.',
              textAlign: TextAlign.center,
              style: TextStyle(fontSize: 13, color: Color(0xFF676E80)),
            ),
            const SizedBox(height: 24),
            Container(
              padding: const EdgeInsets.all(16),
              decoration: BoxDecoration(
                color: Colors.white,
                borderRadius: BorderRadius.circular(16),
                border: Border.all(color: const Color(0xFFE9EEFF), width: 2),
                boxShadow: const [
                  BoxShadow(color: Color(0x0A000000), blurRadius: 10),
                ],
              ),
              child: qrCodeState.when(
                data: (data) {
                  final token = data['qrToken'] as String?;
                  if (token == null) {
                    return const SizedBox(
                      width: 200,
                      height: 200,
                      child: Center(child: Text('Lỗi mã QR')),
                    );
                  }
                  return QrImageView(
                    data: token,
                    version: QrVersions.auto,
                    size: 200.0,
                    eyeStyle: const QrEyeStyle(
                      eyeShape: QrEyeShape.square,
                      color: AppTheme.primary,
                    ),
                    dataModuleStyle: const QrDataModuleStyle(
                      dataModuleShape: QrDataModuleShape.square,
                      color: Color(0xFF202638),
                    ),
                  );
                },
                loading: () => const SizedBox(
                  width: 200,
                  height: 200,
                  child: Center(child: CircularProgressIndicator()),
                ),
                error: (error, _) => SizedBox(
                  width: 200,
                  height: 200,
                  child: Center(
                    child: Text(
                      'Không thể tạo mã QR\n${error.toString().replaceAll('Exception: ', '')}',
                      textAlign: TextAlign.center,
                      style: const TextStyle(color: Colors.red, fontSize: 12),
                    ),
                  ),
                ),
              ),
            ),
            const SizedBox(height: 16),
            qrCodeState.maybeWhen(
              data: (data) => const Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  Icon(Icons.refresh, size: 14, color: AppTheme.primary),
                  SizedBox(width: 4),
                  Text(
                    'Tự động làm mới mỗi 30s',
                    style: TextStyle(fontSize: 12, color: AppTheme.primary, fontWeight: FontWeight.w600),
                  ),
                ],
              ),
              orElse: () => const SizedBox.shrink(),
            ),
            const SizedBox(height: 24),
            SizedBox(
              width: double.infinity,
              child: ElevatedButton(
                onPressed: () => Navigator.pop(context),
                style: ElevatedButton.styleFrom(
                  backgroundColor: AppTheme.primary,
                  foregroundColor: Colors.white,
                  elevation: 0,
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(12),
                  ),
                  padding: const EdgeInsets.symmetric(vertical: 14),
                ),
                child: const Text('Đóng', style: TextStyle(fontWeight: FontWeight.w700)),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
