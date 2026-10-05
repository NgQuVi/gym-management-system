import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:url_launcher/url_launcher.dart';
import '../../../../core/theme/app_theme.dart';
import '../../../gym/presentation/widgets/gym_widgets.dart';
import '../../../payment/presentation/providers/payment_provider.dart';
import '../../data/models/membership_package_model.dart';

import '../../../profile/presentation/providers/profile_provider.dart';
import '../../../profile/data/repositories/profile_repository.dart';

class MembershipPackageDetailPage extends ConsumerWidget {
  const MembershipPackageDetailPage({super.key, required this.pkg});

  final MembershipPackageModel pkg;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final profile = ref.watch(profileProvider).value;
    final isCurrentPackage = profile?.activePackageId == pkg.id;
    return Scaffold(
      appBar: AppBar(
        title: const Text('Chi tiết gói tập'),
        backgroundColor: Colors.white,
        surfaceTintColor: Colors.transparent,
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Container(
              padding: const EdgeInsets.all(20),
              decoration: BoxDecoration(
                color: const Color(0xFFF0F4FF),
                borderRadius: BorderRadius.circular(16),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.center,
                children: [
                  Container(
                    padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                    decoration: BoxDecoration(
                      color: AppTheme.primary.withValues(alpha: 0.1),
                      borderRadius: BorderRadius.circular(8),
                    ),
                    child: Text(
                      pkg.packageCode,
                      style: const TextStyle(
                        fontSize: 12,
                        color: AppTheme.primary,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ),
                  const SizedBox(height: 12),
                  Text(
                    pkg.name,
                    textAlign: TextAlign.center,
                    style: const TextStyle(
                      fontSize: 24,
                      fontWeight: FontWeight.w800,
                      color: Color(0xFF202638),
                    ),
                  ),
                  const SizedBox(height: 8),
                  Text(
                    pkg.priceFormatted,
                    style: const TextStyle(
                      fontSize: 28,
                      fontWeight: FontWeight.w800,
                      color: AppTheme.primary,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 24),
            const SectionTitle('Mô tả gói tập'),
            const SizedBox(height: 12),
            Text(
              pkg.description.isNotEmpty
                  ? pkg.description
                  : 'Gói tập này chưa có mô tả chi tiết.',
              style: const TextStyle(
                fontSize: 14,
                color: Color(0xFF4D5365),
                height: 1.5,
              ),
            ),
            const SizedBox(height: 24),
            const SectionTitle('Quyền lợi bao gồm'),
            const SizedBox(height: 16),
            Container(
              padding: const EdgeInsets.all(16),
              decoration: BoxDecoration(
                color: Colors.white,
                borderRadius: BorderRadius.circular(14),
                boxShadow: const [BoxShadow(color: Color(0x0D000000), blurRadius: 8)],
              ),
              child: Column(
                children: [
                  _DetailRow(
                    icon: Icons.calendar_today_outlined,
                    label: 'Thời gian sử dụng',
                    value: pkg.durationLabel,
                  ),
                  const Padding(
                    padding: EdgeInsets.symmetric(vertical: 12),
                    child: Divider(color: Color(0xFFF0F1FF), height: 1),
                  ),
                  _DetailRow(
                    icon: Icons.sports_gymnastics_outlined,
                    label: 'Buổi tập với Huấn luyện viên',
                    value: pkg.ptSessionsIncluded > 0
                        ? '${pkg.ptSessionsIncluded} buổi'
                        : 'Không bao gồm',
                  ),
                  const Padding(
                    padding: EdgeInsets.symmetric(vertical: 12),
                    child: Divider(color: Color(0xFFF0F1FF), height: 1),
                  ),
                  const _DetailRow(
                    icon: Icons.check_circle_outline,
                    label: 'Truy cập toàn bộ thiết bị',
                    value: 'Có',
                  ),
                ],
              ),
            ),
            const SizedBox(height: 32),
              Consumer(
                builder: (context, ref, child) {
                  if (isCurrentPackage && profile?.activeSubscriptionId != null) {
                    return SizedBox(
                      width: double.infinity,
                      child: FilledButton.icon(
                        onPressed: () => _cancelSubscription(context, ref, profile!.activeSubscriptionId!),
                        icon: const Icon(Icons.cancel_outlined),
                        label: const Text(
                          'HỦY GÓI TẬP NÀY',
                          style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700),
                        ),
                        style: FilledButton.styleFrom(
                          backgroundColor: const Color(0xFFFFEBEE),
                          foregroundColor: const Color(0xFFD32F2F),
                          padding: const EdgeInsets.symmetric(vertical: 16),
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(12),
                          ),
                        ),
                      ),
                    );
                  }

                  final paymentState = ref.watch(paymentProvider).value ?? PaymentState();
                  return SizedBox(
                    width: double.infinity,
                    child: FilledButton(
                      onPressed: paymentState.isLoading
                          ? null
                          : () async {
                              final url = await ref.read(paymentProvider.notifier).createVNPayUrl(pkg.id);
                              if (url != null) {
                                final uri = Uri.parse(url);
                                if (await canLaunchUrl(uri)) {
                                  await launchUrl(uri, mode: LaunchMode.externalApplication);
                                  if (context.mounted) {
                                    showDialog(
                                      context: context,
                                      barrierDismissible: false,
                                      builder: (context) => AlertDialog(
                                        title: const Text('Thanh toán VNPay'),
                                        content: const Text(
                                            'Vui lòng hoàn tất thanh toán trên trình duyệt web, sau đó bấm Xác nhận để tiếp tục.'),
                                        actions: [
                                          TextButton(
                                            onPressed: () {
                                              Navigator.of(context).popUntil((route) => route.isFirst);
                                              ref.invalidate(profileProvider);
                                              ScaffoldMessenger.of(context).showSnackBar(
                                                const SnackBar(content: Text('Vui lòng kiểm tra Tài khoản để xem gói tập đã mua.')),
                                              );
                                            },
                                            child: const Text('Đã hoàn tất thanh toán'),
                                          ),
                                        ],
                                      ),
                                    );
                                  }
                                } else {
                                  if (context.mounted) {
                                    showMessage(context, 'Không thể mở liên kết thanh toán VNPay');
                                  }
                                }
                              } else {
                                if (context.mounted) {
                                  showMessage(context, ref.read(paymentProvider).value?.error ?? 'Đã có lỗi xảy ra');
                                }
                              }
                            },
                      style: FilledButton.styleFrom(
                        padding: const EdgeInsets.symmetric(vertical: 16),
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(12),
                        ),
                      ),
                      child: paymentState.isLoading
                          ? const SizedBox(
                              width: 24,
                              height: 24,
                              child: CircularProgressIndicator(color: Colors.white, strokeWidth: 2),
                            )
                          : const Text(
                              'MUA GÓI TẬP NÀY QUA VNPAY',
                              style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700),
                            ),
                    ),
                  );
                },
              ),
          ],
        ),
      ),
    );
  }

  Future<void> _cancelSubscription(BuildContext context, WidgetRef ref, String subscriptionId) async {
    final accepted = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Hủy gói tập'),
        content: const Text('Bạn có chắc muốn hủy gói tập hiện tại không? Hành động này không thể hoàn tác.'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(dialogContext, false),
            child: const Text('Không'),
          ),
          FilledButton(
            style: FilledButton.styleFrom(backgroundColor: const Color(0xFFD32F2F)),
            onPressed: () => Navigator.pop(dialogContext, true),
            child: const Text('Hủy gói tập'),
          ),
        ],
      ),
    );
    if (accepted == true) {
      if (!context.mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Đang xử lý...')),
      );
      try {
        final repository = ref.read(profileRepositoryProvider);
        await repository.cancelSubscription(subscriptionId);
        if (!context.mounted) return;
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Hủy gói tập thành công')),
        );
        ref.invalidate(profileProvider);
      } catch (e) {
        if (!context.mounted) return;
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Lỗi: $e')),
        );
      }
    }
  }
}

class _DetailRow extends StatelessWidget {
  const _DetailRow({
    required this.icon,
    required this.label,
    required this.value,
  });

  final IconData icon;
  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(icon, size: 20, color: AppTheme.primary),
        const SizedBox(width: 12),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                label,
                style: const TextStyle(
                  fontSize: 12,
                  color: Color(0xFF73798B),
                ),
              ),
              const SizedBox(height: 4),
              Text(
                value,
                style: const TextStyle(
                  fontSize: 14,
                  fontWeight: FontWeight.w600,
                  color: Color(0xFF202638),
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }
}
