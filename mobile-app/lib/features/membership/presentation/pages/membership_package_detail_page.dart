import 'package:flutter/material.dart';
import '../../../../core/theme/app_theme.dart';
import '../../../gym/presentation/widgets/gym_widgets.dart';
import '../../data/models/membership_package_model.dart';

class MembershipPackageDetailPage extends StatelessWidget {
  const MembershipPackageDetailPage({super.key, required this.pkg});

  final MembershipPackageModel pkg;

  @override
  Widget build(BuildContext context) {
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
            SizedBox(
              width: double.infinity,
              child: FilledButton(
                onPressed: () {
                  showMessage(context, 'Tính năng mua gói tập đang được phát triển');
                },
                style: FilledButton.styleFrom(
                  padding: const EdgeInsets.symmetric(vertical: 16),
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(12),
                  ),
                ),
                child: const Text(
                  'MUA GÓI TẬP NÀY',
                  style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700),
                ),
              ),
            ),
          ],
        ),
      ),
    );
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
