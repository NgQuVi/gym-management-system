import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../../core/theme/app_theme.dart';
import '../../domain/gym_models.dart';
import '../providers/gym_providers.dart';
import '../widgets/gym_widgets.dart';

class MemberAppointmentsPage extends ConsumerStatefulWidget {
  const MemberAppointmentsPage({super.key});
  @override
  ConsumerState<MemberAppointmentsPage> createState() =>
      _MemberAppointmentsPageState();
}

class _MemberAppointmentsPageState
    extends ConsumerState<MemberAppointmentsPage> {
  int filter = 0;
  @override
  Widget build(BuildContext context) {
    final bookings = ref.watch(memberBookingsProvider);
    return RefreshIndicator(
      onRefresh: () => ref.refresh(memberBookingsProvider.future),
      child: ListView(
        padding: const EdgeInsets.fromLTRB(14, 18, 14, 100),
        children: [
          const SectionTitle('Lịch tập PT của tôi'),
          const SizedBox(height: 12),
          SegmentedButton<int>(
            segments: const [
              ButtonSegment(value: 0, label: Text('Tất cả')),
              ButtonSegment(value: 1, label: Text('Sắp tới')),
              ButtonSegment(value: 2, label: Text('Đã qua')),
            ],
            selected: {filter},
            showSelectedIcon: false,
            onSelectionChanged: (value) => setState(() => filter = value.first),
          ),
          const SizedBox(height: 14),
          bookings.when(
            loading: () => const SizedBox(height: 300, child: LoadingOrError()),
            error: (error, _) => SizedBox(
              height: 300,
              child: LoadingOrError(
                error: error,
                onRetry: () => ref.invalidate(memberBookingsProvider),
              ),
            ),
            data: (items) {
              final now = DateTime.now();
              final visible = items
                  .where(
                    (item) =>
                        filter == 0 ||
                        (filter == 1
                            ? item.startAt.isAfter(now)
                            : item.startAt.isBefore(now)),
                  )
                  .toList();
              if (visible.isEmpty) {
                return const EmptyState(
                  icon: Icons.calendar_month_outlined,
                  message: 'Bạn chưa có lịch hẹn trong mục này',
                );
              }
              return Column(
                children: visible
                    .map((booking) => _MemberBookingCard(booking: booking))
                    .toList(),
              );
            },
          ),
        ],
      ),
    );
  }
}

class _MemberBookingCard extends ConsumerWidget {
  const _MemberBookingCard({required this.booking});
  final PtBooking booking;
  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final canCancel =
        (booking.status == BookingStatus.pending ||
            booking.status == BookingStatus.confirmed) &&
        DateTime.now().isBefore(
          booking.startAt.subtract(const Duration(minutes: 60)),
        );
    final canReview = booking.status == BookingStatus.completed;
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
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              AvatarImage(
                name: booking.trainerName,
                url: booking.trainerAvatarUrl,
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      booking.trainerName,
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
          if (booking.rejectionReason != null ||
              booking.cancelReason != null) ...[
            const SizedBox(height: 10),
            Align(
              alignment: Alignment.centerLeft,
              child: Text(
                'Lý do: ${booking.rejectionReason ?? booking.cancelReason}',
                style: const TextStyle(fontSize: 11, color: Color(0xFFD74848)),
              ),
            ),
          ],
          if (booking.status == BookingStatus.completed &&
              booking.ratingStars != null) ...[
            const SizedBox(height: 9),
            Row(
              mainAxisAlignment: MainAxisAlignment.end,
              children: [
                const Icon(
                  Icons.star_rounded,
                  size: 17,
                  color: Color(0xFFFFB800),
                ),
                Text(
                  '${booking.ratingStars}/5',
                  style: const TextStyle(fontWeight: FontWeight.w700),
                ),
              ],
            ),
          ],
          if (canCancel || canReview) ...[
            const Divider(height: 22),
            Row(
              mainAxisAlignment: MainAxisAlignment.end,
              children: [
                if (canCancel)
                  OutlinedButton.icon(
                    onPressed: () => _cancel(context, ref),
                    icon: const Icon(Icons.close, size: 16),
                    label: const Text('Hủy lịch'),
                  ),
                if (canReview) ...[
                  const SizedBox(width: 8),
                  FilledButton.icon(
                    onPressed: () => _review(context, ref),
                    icon: const Icon(Icons.star_outline, size: 17),
                    label: Text(
                      booking.ratingStars == null ? 'Đánh giá' : 'Sửa đánh giá',
                    ),
                  ),
                ],
              ],
            ),
          ],
        ],
      ),
    );
  }

  Future<void> _cancel(BuildContext context, WidgetRef ref) async {
    final reason = await _reasonDialog(
      context,
      'Hủy lịch tập',
      'Nhập lý do hủy lịch',
    );
    if (reason == null || !context.mounted) return;
    try {
      await ref.read(gymRepositoryProvider).cancelMember(booking.id, reason);
      refreshGymData(ref);
      if (context.mounted) {
        showMessage(context, 'Đã hủy lịch và mở lại khung giờ');
      }
    } catch (error) {
      if (context.mounted) {
        showMessage(context, friendlyError(error), error: true);
      }
    }
  }

  Future<void> _review(BuildContext context, WidgetRef ref) async {
    final result = await showDialog<(int, String)?>(
      context: context,
      builder: (_) => _ReviewDialog(booking: booking),
    );
    if (result == null || !context.mounted) return;
    try {
      await ref
          .read(gymRepositoryProvider)
          .review(
            booking.id,
            result.$1,
            result.$2,
            editing: booking.ratingStars != null,
          );
      ref.invalidate(memberBookingsProvider);
      ref.invalidate(trainersProvider);
      if (context.mounted) {
        showMessage(
          context,
          booking.ratingStars == null
              ? 'Cảm ơn bạn đã gửi đánh giá'
              : 'Đã cập nhật đánh giá',
        );
      }
    } catch (error) {
      if (context.mounted) {
        showMessage(context, friendlyError(error), error: true);
      }
    }
  }
}

class _ReviewDialog extends StatefulWidget {
  const _ReviewDialog({required this.booking});
  final PtBooking booking;
  @override
  State<_ReviewDialog> createState() => _ReviewDialogState();
}

class _ReviewDialogState extends State<_ReviewDialog> {
  late int stars = widget.booking.ratingStars ?? 0;
  late final TextEditingController comment = TextEditingController(
    text: widget.booking.reviewComment ?? '',
  );
  @override
  void dispose() {
    comment.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => AlertDialog(
    title: Text(
      widget.booking.ratingStars == null ? 'Đánh giá PT' : 'Chỉnh sửa đánh giá',
    ),
    content: Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        Text(
          widget.booking.trainerName,
          style: const TextStyle(fontWeight: FontWeight.w700),
        ),
        const SizedBox(height: 10),
        Row(
          mainAxisAlignment: MainAxisAlignment.center,
          children: List.generate(
            5,
            (index) => IconButton(
              onPressed: () => setState(() => stars = index + 1),
              icon: Icon(
                index < stars ? Icons.star_rounded : Icons.star_outline_rounded,
                color: const Color(0xFFFFB800),
                size: 31,
              ),
            ),
          ),
        ),
        TextField(
          controller: comment,
          maxLines: 3,
          maxLength: 2000,
          decoration: const InputDecoration(
            labelText: 'Nhận xét (không bắt buộc)',
            border: OutlineInputBorder(),
          ),
        ),
      ],
    ),
    actions: [
      TextButton(
        onPressed: () => Navigator.pop(context),
        child: const Text('Hủy'),
      ),
      FilledButton(
        onPressed: stars == 0
            ? null
            : () => Navigator.pop(context, (stars, comment.text)),
        child: const Text('Lưu đánh giá'),
      ),
    ],
  );
}

Future<String?> _reasonDialog(
  BuildContext context,
  String title,
  String hint,
) async {
  final controller = TextEditingController();
  final result = await showDialog<String>(
    context: context,
    builder: (context) => AlertDialog(
      title: Text(title),
      content: TextField(
        controller: controller,
        maxLines: 3,
        maxLength: 500,
        autofocus: true,
        decoration: InputDecoration(
          hintText: hint,
          border: const OutlineInputBorder(),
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
          child: const Text('Xác nhận'),
        ),
      ],
    ),
  );
  controller.dispose();
  return result;
}
