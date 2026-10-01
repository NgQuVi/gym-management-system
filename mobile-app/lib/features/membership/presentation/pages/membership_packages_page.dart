import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../../core/theme/app_theme.dart';
import '../../../gym/presentation/widgets/gym_widgets.dart';
import '../../data/models/membership_package_model.dart';
import '../providers/membership_provider.dart';
import 'membership_package_detail_page.dart';

class MembershipPackagesPage extends ConsumerWidget {
  const MembershipPackagesPage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final packages = ref.watch(membershipPackagesProvider);

    return Scaffold(
      appBar: AppBar(
        title: const Text('Gói tập Gym'),
        backgroundColor: Colors.white,
        surfaceTintColor: Colors.transparent,
      ),
      body: packages.when(
        loading: () => const LoadingOrError(),
        error: (err, _) => LoadingOrError(
          error: err,
          onRetry: () => ref.invalidate(membershipPackagesProvider),
        ),
        data: (data) {
          if (data.isEmpty) {
            return const EmptyState(
              icon: Icons.card_membership,
              message: 'Hiện chưa có gói tập nào.',
            );
          }
          return ListView.separated(
            padding: const EdgeInsets.all(16),
            itemCount: data.length,
            separatorBuilder: (_, __) => const SizedBox(height: 16),
            itemBuilder: (context, index) {
              final pkg = data[index];
              return _PackageCard(pkg: pkg);
            },
          );
        },
      ),
    );
  }
}

class _PackageCard extends StatelessWidget {
  const _PackageCard({required this.pkg});

  final MembershipPackageModel pkg;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: () => Navigator.push(
        context,
        MaterialPageRoute(builder: (_) => MembershipPackageDetailPage(pkg: pkg)),
      ),
      borderRadius: BorderRadius.circular(16),
      child: Container(
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: const Color(0xFFE3E9FF), width: 1.5),
        boxShadow: const [
          BoxShadow(
            color: Color(0x0A000000),
            blurRadius: 10,
            offset: Offset(0, 4),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Container(
            padding: const EdgeInsets.all(16),
            decoration: const BoxDecoration(
              color: Color(0xFFF0F4FF),
              borderRadius: BorderRadius.vertical(top: Radius.circular(14)),
            ),
            child: Row(
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        pkg.name,
                        style: const TextStyle(
                          fontSize: 18,
                          fontWeight: FontWeight.w800,
                          color: Color(0xFF202638),
                        ),
                      ),
                      const SizedBox(height: 4),
                      Text(
                        pkg.packageCode,
                        style: const TextStyle(
                          fontSize: 12,
                          color: AppTheme.primary,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                    ],
                  ),
                ),
                Text(
                  pkg.priceFormatted,
                  style: const TextStyle(
                    fontSize: 20,
                    fontWeight: FontWeight.w800,
                    color: AppTheme.primary,
                  ),
                ),
              ],
            ),
          ),
          Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                if (pkg.description.isNotEmpty) ...[
                  Text(
                    pkg.description,
                    style: const TextStyle(
                      fontSize: 13,
                      color: Color(0xFF4D5365),
                      height: 1.4,
                    ),
                  ),
                  const SizedBox(height: 16),
                  const Divider(color: Color(0xFFE3E9FF), height: 1),
                  const SizedBox(height: 16),
                ],
                _BenefitRow(
                  icon: Icons.calendar_today_outlined,
                  text: 'Thời hạn: ${pkg.durationLabel}',
                ),
                const SizedBox(height: 12),
                _BenefitRow(
                  icon: Icons.sports_gymnastics_outlined,
                  text: pkg.ptSessionsIncluded > 0
                      ? 'Tặng ${pkg.ptSessionsIncluded} buổi tập với PT'
                      : 'Không bao gồm buổi tập với PT',
                  active: pkg.ptSessionsIncluded > 0,
                ),
                const SizedBox(height: 20),
                SizedBox(
                  width: double.infinity,
                  child: FilledButton(
                    onPressed: () => Navigator.push(
                      context,
                      MaterialPageRoute(builder: (_) => MembershipPackageDetailPage(pkg: pkg)),
                    ),
                    style: FilledButton.styleFrom(
                      padding: const EdgeInsets.symmetric(vertical: 14),
                      backgroundColor: const Color(0xFFF0F4FF),
                      foregroundColor: AppTheme.primary,
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(10),
                      ),
                    ),
                    child: const Text(
                      'Xem chi tiết',
                      style: TextStyle(fontWeight: FontWeight.w700),
                    ),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    ),
    );
  }
}

class _BenefitRow extends StatelessWidget {
  const _BenefitRow({
    required this.icon,
    required this.text,
    this.active = true,
  });

  final IconData icon;
  final String text;
  final bool active;

  @override
  Widget build(BuildContext context) {
    final color = active ? const Color(0xFF202638) : const Color(0xFF9DA5B8);
    return Row(
      children: [
        Icon(icon, size: 20, color: active ? AppTheme.primary : color),
        const SizedBox(width: 12),
        Expanded(
          child: Text(
            text,
            style: TextStyle(fontSize: 14, color: color, fontWeight: active ? FontWeight.w600 : FontWeight.w400),
          ),
        ),
      ],
    );
  }
}
