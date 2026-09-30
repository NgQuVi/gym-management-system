import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../../core/theme/app_theme.dart';
import '../../domain/gym_models.dart';
import '../providers/gym_providers.dart';
import '../widgets/gym_widgets.dart';

class TrainerBookingsPage extends ConsumerStatefulWidget {
  const TrainerBookingsPage({super.key});
  @override
  ConsumerState<TrainerBookingsPage> createState() =>
      _TrainerBookingsPageState();
}

class _TrainerBookingsPageState extends ConsumerState<TrainerBookingsPage> {
  int tab = 0;
  @override
  Widget build(BuildContext context) {
    final bookings = ref.watch(trainerBookingsProvider);
    return RefreshIndicator(
      onRefresh: () => ref.refresh(trainerBookingsProvider.future),
      child: ListView(
        padding: const EdgeInsets.fromLTRB(14, 18, 14, 100),
        children: [
          const SectionTitle('Lịch dạy và yêu cầu'),
          const SizedBox(height: 12),
          SegmentedButton<int>(
            segments: const [
              ButtonSegment(
                value: 0,
                icon: Icon(Icons.inbox_outlined),
                label: Text('Yêu cầu'),
              ),
              ButtonSegment(
                value: 1,
                icon: Icon(Icons.calendar_month_outlined),
                label: Text('Toàn bộ lịch'),
              ),
            ],
            selected: {tab},
            showSelectedIcon: false,
            onSelectionChanged: (value) => setState(() => tab = value.first),
          ),
          const SizedBox(height: 14),
          bookings.when(
            loading: () => const SizedBox(height: 300, child: LoadingOrError()),
            error: (error, _) => SizedBox(
              height: 300,
              child: LoadingOrError(
                error: error,
                onRetry: () => ref.invalidate(trainerBookingsProvider),
              ),
            ),
            data: (items) {
              final visible = tab == 0
                  ? items
                        .where((item) => item.status == BookingStatus.pending)
                        .toList()
                  : items;
              if (visible.isEmpty) {
                return EmptyState(
                  icon: tab == 0
                      ? Icons.inbox_outlined
                      : Icons.calendar_month_outlined,
                  message: tab == 0
                      ? 'Không có yêu cầu đang chờ xử lý'
                      : 'Bạn chưa có lịch dạy nào',
                );
              }
              return Column(
                children: visible
                    .map((booking) => _TrainerBookingCard(booking: booking))
                    .toList(),
              );
            },
          ),
        ],
      ),
    );
  }
}

class _TrainerBookingCard extends ConsumerWidget {
  const _TrainerBookingCard({required this.booking});
  final PtBooking booking;
  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final canComplete =
        booking.status == BookingStatus.confirmed &&
        !DateTime.now().isBefore(booking.endAt);
    return Container(
      margin: const EdgeInsets.only(bottom: 12),
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(14),
        boxShadow: const [BoxShadow(color: Color(0x0D000000), blurRadius: 8)],
      ),
      child: Column(
        children: [
          InkWell(
            onTap: () => _showMember(context),
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                AvatarImage(
                  name: booking.memberName,
                  url: booking.memberAvatarUrl,
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        booking.memberName,
                        style: const TextStyle(
                          fontSize: 15,
                          fontWeight: FontWeight.w800,
                        ),
                      ),
                      const SizedBox(height: 6),
                      Row(
                        children: [
                          const Icon(
                            Icons.schedule,
                            size: 15,
                            color: AppTheme.primary,
                          ),
                          const SizedBox(width: 5),
                          Text(
                            '${formatTime(booking.startAt)} - ${formatTime(booking.endAt)} • ${formatDate(booking.startAt)}',
                            style: const TextStyle(fontSize: 11),
                          ),
                        ],
                      ),
                    ],
                  ),
                ),
                StatusChip(booking.status),
              ],
            ),
          ),
          if (booking.rejectionReason != null ||
              booking.cancelReason != null) ...[
            const SizedBox(height: 9),
            Align(
              alignment: Alignment.centerLeft,
              child: Text(
                'Lý do: ${booking.rejectionReason ?? booking.cancelReason}',
                style: const TextStyle(fontSize: 11, color: Color(0xFFD74848)),
              ),
            ),
          ],
          if (booking.status == BookingStatus.pending ||
              booking.status == BookingStatus.confirmed) ...[
            const Divider(height: 22),
            Wrap(
              alignment: WrapAlignment.end,
              spacing: 8,
              runSpacing: 8,
              children: [
                if (booking.status == BookingStatus.pending) ...[
                  OutlinedButton(
                    onPressed: () => _reasonAction(context, ref, false),
                    child: const Text('Từ chối'),
                  ),
                  FilledButton.icon(
                    onPressed: () => _confirm(context, ref),
                    icon: const Icon(Icons.check, size: 17),
                    label: const Text('Xác nhận'),
                  ),
                ],
                if (booking.status == BookingStatus.confirmed) ...[
                  OutlinedButton.icon(
                    onPressed: () => _reasonAction(context, ref, true),
                    icon: const Icon(Icons.close, size: 16),
                    label: const Text('Hủy lịch'),
                  ),
                  FilledButton.icon(
                    onPressed: canComplete
                        ? () => _complete(context, ref)
                        : null,
                    icon: const Icon(Icons.task_alt, size: 17),
                    label: const Text('Hoàn thành'),
                  ),
                ],
              ],
            ),
            if (booking.status == BookingStatus.confirmed && !canComplete)
              const Align(
                alignment: Alignment.centerRight,
                child: Text(
                  'Có thể hoàn thành sau giờ kết thúc',
                  style: TextStyle(fontSize: 9, color: Color(0xFF8D94A5)),
                ),
              ),
          ],
        ],
      ),
    );
  }

  Future<void> _confirm(BuildContext context, WidgetRef ref) async {
    try {
      await ref.read(gymRepositoryProvider).confirm(booking.id);
      refreshGymData(ref);
      if (context.mounted) showMessage(context, 'Đã xác nhận lịch tập');
    } catch (error) {
      if (context.mounted) {
        showMessage(context, friendlyError(error), error: true);
      }
    }
  }

  Future<void> _reasonAction(
    BuildContext context,
    WidgetRef ref,
    bool cancel,
  ) async {
    final controller = TextEditingController();
    final reason = await showDialog<String>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text(cancel ? 'Hủy lịch đã xác nhận' : 'Từ chối yêu cầu'),
        content: TextField(
          controller: controller,
          autofocus: true,
          maxLines: 3,
          maxLength: 500,
          decoration: const InputDecoration(
            labelText: 'Lý do bắt buộc',
            border: OutlineInputBorder(),
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context),
            child: const Text('Quay lại'),
          ),
          FilledButton(
            onPressed: () {
              if (controller.text.trim().isNotEmpty) {
                Navigator.pop(context, controller.text.trim());
              }
            },
            child: Text(cancel ? 'Hủy lịch' : 'Từ chối'),
          ),
        ],
      ),
    );
    controller.dispose();
    if (reason == null || !context.mounted) return;
    try {
      final repo = ref.read(gymRepositoryProvider);
      if (cancel) {
        await repo.cancelTrainer(booking.id, reason);
      } else {
        await repo.reject(booking.id, reason);
      }
      refreshGymData(ref);
      if (context.mounted) {
        showMessage(
          context,
          cancel ? 'Đã hủy lịch và khóa khung giờ' : 'Đã từ chối yêu cầu',
        );
      }
    } catch (error) {
      if (context.mounted) {
        showMessage(context, friendlyError(error), error: true);
      }
    }
  }

  Future<void> _complete(BuildContext context, WidgetRef ref) async {
    final accepted = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Hoàn thành buổi tập'),
        content: const Text(
          'Xác nhận hội viên đã tập xong? Hệ thống sẽ trừ 1 lượt PT.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('Chưa'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(context, true),
            child: const Text('Xác nhận'),
          ),
        ],
      ),
    );
    if (accepted != true || !context.mounted) return;
    try {
      await ref.read(gymRepositoryProvider).complete(booking.id);
      refreshGymData(ref);
      if (context.mounted) {
        showMessage(context, 'Đã hoàn thành buổi tập và trừ 1 lượt PT');
      }
    } catch (error) {
      if (context.mounted) {
        showMessage(context, friendlyError(error), error: true);
      }
    }
  }

  void _showMember(BuildContext context) => showModalBottomSheet<void>(
    context: context,
    showDragHandle: true,
    builder: (_) => SafeArea(
      child: Padding(
        padding: const EdgeInsets.fromLTRB(20, 8, 20, 24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            AvatarImage(
              name: booking.memberName,
              url: booking.memberAvatarUrl,
              radius: 39,
            ),
            const SizedBox(height: 10),
            Text(
              booking.memberName,
              style: const TextStyle(fontSize: 19, fontWeight: FontWeight.w800),
            ),
            const SizedBox(height: 16),
            ListTile(
              leading: const Icon(
                Icons.phone_outlined,
                color: AppTheme.primary,
              ),
              title: const Text('Số điện thoại'),
              subtitle: Text(booking.memberPhone),
            ),
            ListTile(
              leading: const Icon(
                Icons.email_outlined,
                color: AppTheme.primary,
              ),
              title: const Text('Email'),
              subtitle: Text(booking.memberEmail),
            ),
          ],
        ),
      ),
    ),
  );
}
