import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../../core/theme/app_theme.dart';
import '../../../auth/domain/auth_user.dart';
import '../../../auth/presentation/providers/auth_provider.dart';
import '../../../gym/presentation/widgets/gym_widgets.dart';
import '../../data/models/member_profile_model.dart';
import '../providers/profile_provider.dart';
import '../../../membership/presentation/pages/membership_hold_request_page.dart';
import 'workout_history_page.dart';
import 'inbody_history_page.dart';

class ProfilePage extends ConsumerWidget {
  const ProfilePage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final profile = ref.watch(profileProvider);
    final auth = ref.watch(authProvider).value;
    final isMember = auth?.session?.user.role == UserRole.member;
    
    return profile.when(
      loading: () => const LoadingOrError(),
      error: (error, _) => LoadingOrError(
        error: error,
        onRetry: () => ref.invalidate(profileProvider),
      ),
      data: (value) => RefreshIndicator(
        onRefresh: () => ref.refresh(profileProvider.future),
        child: ListView(
          physics: const AlwaysScrollableScrollPhysics(),
          padding: const EdgeInsets.fromLTRB(14, 18, 14, 100),
          children: [
            const SectionTitle('Tài khoản'),
            const SizedBox(height: 16),
            _Header(profile: value),
            const SizedBox(height: 16),
            _InfoCard(
              children: [
                _ProfileRow(Icons.phone_outlined, 'Số điện thoại', value.phone),
                _ProfileRow(Icons.email_outlined, 'Email', value.email),
                _ProfileRow(
                  Icons.person_outline,
                  'Giới tính',
                  _genderLabel(value.gender),
                ),
                _ProfileRow(
                  Icons.cake_outlined,
                  'Ngày sinh',
                  value.birthDate ?? 'Chưa cập nhật',
                ),
                _ProfileRow(
                  Icons.location_on_outlined,
                  'Địa chỉ',
                  value.address ?? 'Chưa cập nhật',
                ),
                _ProfileRow(
                  Icons.calendar_today_outlined,
                  'Ngày tham gia',
                  value.joinDate ?? 'Chưa cập nhật',
                ),
              ],
            ),
            if (isMember && value.activePackageName != null) ...[
              const SizedBox(height: 16),
              const Text(
                'Gói tập hiện tại',
                style: TextStyle(fontSize: 15, fontWeight: FontWeight.w800),
              ),
              const SizedBox(height: 9),
              _InfoCard(
                children: [
                  _ProfileRow(
                    Icons.card_membership,
                    'Tên gói',
                    value.activePackageName!,
                  ),
                  _ProfileRow(
                    Icons.info_outline,
                    'Trạng thái',
                    value.activePackageStatus == 'ON_HOLD' ? 'Đang bảo lưu' : (value.activePackageStatus == 'ACTIVE' ? 'Đang kích hoạt' : 'Không xác định'),
                  ),
                  _ProfileRow(
                    Icons.date_range,
                    'Ngày hết hạn',
                    value.membershipEndDate ?? 'Không có',
                  ),
                ],
              ),
            ],
            const SizedBox(height: 16),
            const Text(
              'Chỉ số cơ thể',
              style: TextStyle(fontSize: 15, fontWeight: FontWeight.w800),
            ),
            const SizedBox(height: 9),
            _InfoCard(
              children: [
                _ProfileRow(
                  Icons.height,
                  'Chiều cao',
                  value.height == null ? 'Chưa cập nhật' : '${value.height} cm',
                ),
                _ProfileRow(
                  Icons.monitor_weight_outlined,
                  'Cân nặng',
                  value.weight == null ? 'Chưa cập nhật' : '${value.weight} kg',
                ),
                _ProfileRow(
                  Icons.fitness_center_outlined,
                  'Chỉ số BMI',
                  value.bmi == null ? 'Chưa cập nhật' : '${value.bmi}',
                ),
              ],
            ),
            const SizedBox(height: 16),
            if (isMember) ...[
              SizedBox(
                width: double.infinity,
                child: FilledButton.icon(
                  onPressed: () => Navigator.push(
                    context,
                    MaterialPageRoute(builder: (_) => const WorkoutHistoryPage()),
                  ),
                  icon: const Icon(Icons.history),
                  label: const Text('Lịch sử tập luyện'),
                  style: FilledButton.styleFrom(
                    backgroundColor: const Color(0xFFE7EDFF),
                    foregroundColor: const Color(0xFF0F3277),
                    padding: const EdgeInsets.symmetric(vertical: 14),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(10),
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 12),
              SizedBox(
                width: double.infinity,
                child: FilledButton.icon(
                  onPressed: () => Navigator.push(
                    context,
                    MaterialPageRoute(builder: (_) => const InBodyHistoryPage()),
                  ),
                  icon: const Icon(Icons.monitor_weight_outlined),
                  label: const Text('Lịch sử đo InBody'),
                  style: FilledButton.styleFrom(
                    backgroundColor: const Color(0xFFE8F5E9),
                    foregroundColor: const Color(0xFF2E7D32),
                    padding: const EdgeInsets.symmetric(vertical: 14),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(10),
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 12),
              SizedBox(
                width: double.infinity,
                child: FilledButton.icon(
                  onPressed: () => Navigator.push(
                    context,
                    MaterialPageRoute(builder: (_) => const MembershipHoldRequestPage()),
                  ),
                  icon: const Icon(Icons.pause_circle_outline),
                  label: const Text('Bảo lưu gói tập'),
                  style: FilledButton.styleFrom(
                    backgroundColor: const Color(0xFFFFF0C2),
                    foregroundColor: const Color(0xFFD48806),
                    padding: const EdgeInsets.symmetric(vertical: 14),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(10),
                    ),
                  ),
                ),
              ),
              if (value.activeSubscriptionId != null) ...[
                const SizedBox(height: 12),
                SizedBox(
                  width: double.infinity,
                  child: FilledButton.icon(
                    onPressed: () => _cancelSubscription(context, ref, value.activeSubscriptionId!),
                    icon: const Icon(Icons.cancel_outlined),
                    label: const Text('Hủy gói tập'),
                    style: FilledButton.styleFrom(
                      backgroundColor: const Color(0xFFFFEBEE),
                      foregroundColor: const Color(0xFFD32F2F),
                      padding: const EdgeInsets.symmetric(vertical: 14),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(10),
                      ),
                    ),
                  ),
                ),
              ],
              const SizedBox(height: 12),
            ],
            SizedBox(
              width: double.infinity,
              child: OutlinedButton.icon(
                onPressed: () => _logout(context, ref),
                icon: const Icon(Icons.logout),
                label: const Text('Đăng xuất'),
                style: OutlinedButton.styleFrom(
                  foregroundColor: const Color(0xFFD74848),
                  side: const BorderSide(color: Color(0xFFF0B8B8)),
                  padding: const EdgeInsets.symmetric(vertical: 13),
                ),
              ),
            ),
            const SizedBox(height: 9),
            const Center(
              child: Text(
                'Thông tin hồ sơ do quản trị viên cập nhật',
                style: TextStyle(fontSize: 10, color: Color(0xFF8D94A5)),
              ),
            ),
          ],
        ),
      ),
    );
  }

  static String _genderLabel(String gender) => switch (gender) {
    'MALE' => 'Nam',
    'FEMALE' => 'Nữ',
    _ => 'Khác',
  };

  Future<void> _logout(BuildContext context, WidgetRef ref) async {
    final accepted = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Đăng xuất'),
        content: const Text('Bạn có chắc muốn kết thúc phiên đăng nhập?'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(dialogContext, false),
            child: const Text('Hủy'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(dialogContext, true),
            child: const Text('Đăng xuất'),
          ),
        ],
      ),
    );
    if (accepted == true) await ref.read(authProvider.notifier).logout();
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

class _Header extends StatelessWidget {
  const _Header({required this.profile});
  final MemberProfileModel profile;

  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.all(18),
    decoration: BoxDecoration(
      borderRadius: BorderRadius.circular(16),
      gradient: const LinearGradient(
        colors: [Color(0xFF0878FF), Color(0xFF284ED8)],
      ),
    ),
    child: Row(
      children: [
        AvatarImage(
          name: profile.fullName,
          url: profile.avatarUrl,
          radius: 39,
        ),
        const SizedBox(width: 14),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                profile.fullName,
                style: const TextStyle(
                  color: Colors.white,
                  fontSize: 20,
                  fontWeight: FontWeight.w800,
                ),
              ),
              const SizedBox(height: 4),
              Text(
                profile.memberCode ?? 'HỘI VIÊN',
                style: const TextStyle(
                  color: Color(0xFFDCE8FF),
                  fontSize: 10,
                  fontWeight: FontWeight.w700,
                ),
              ),
            ],
          ),
        ),
      ],
    ),
  );
}

class _InfoCard extends StatelessWidget {
  const _InfoCard({required this.children});
  final List<Widget> children;

  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.symmetric(horizontal: 15),
    decoration: BoxDecoration(
      color: Colors.white,
      borderRadius: BorderRadius.circular(14),
      boxShadow: const [BoxShadow(color: Color(0x0D000000), blurRadius: 8)],
    ),
    child: Column(children: children),
  );
}

class _ProfileRow extends StatelessWidget {
  const _ProfileRow(this.icon, this.label, this.value);
  final IconData icon;
  final String label;
  final String value;

  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsets.symmetric(vertical: 13),
    child: Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(icon, size: 20, color: AppTheme.primary),
        const SizedBox(width: 11),
        SizedBox(
          width: 96,
          child: Text(
            label,
            style: const TextStyle(fontSize: 12, color: Color(0xFF73798B)),
          ),
        ),
        Expanded(
          child: Text(
            value,
            style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w700),
          ),
        ),
      ],
    ),
  );
}
