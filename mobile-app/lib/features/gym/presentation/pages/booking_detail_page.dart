import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../domain/gym_models.dart';
import '../providers/gym_providers.dart';
import '../widgets/gym_widgets.dart';

class BookingDetailPage extends ConsumerWidget {
  const BookingDetailPage({
    super.key,
    required this.bookingId,
    required this.isTrainer,
  });

  final String bookingId;
  final bool isTrainer;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final bookings = ref.watch(
      isTrainer ? trainerBookingsProvider : memberBookingsProvider,
    );
    return Scaffold(
      appBar: AppBar(title: const Text('Chi tiết lịch hẹn')),
      body: bookings.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (error, _) => Center(child: LoadingOrError(error: error)),
        data: (items) {
          PtBooking? booking;
          for (final item in items) {
            if (item.id == bookingId) {
              booking = item;
              break;
            }
          }
          if (booking == null) {
            return const Center(child: Text('Không tìm thấy lịch hẹn này'));
          }
          return ListView(
            padding: const EdgeInsets.all(20),
            children: [
              Text(
                isTrainer ? booking.memberName : booking.trainerName,
                style: Theme.of(context).textTheme.headlineSmall,
              ),
              const SizedBox(height: 16),
              _DetailRow('Trạng thái', bookingStatusLabel(booking.status)),
              _DetailRow('Ngày tập', formatDate(booking.startAt)),
              _DetailRow(
                'Khung giờ',
                '${formatTime(booking.startAt)} – ${formatTime(booking.endAt)}',
              ),
              _DetailRow('Hội viên', booking.memberName),
              _DetailRow('Huấn luyện viên', booking.trainerName),
              if (booking.memberNotes?.isNotEmpty == true)
                _DetailRow('Ghi chú hội viên', booking.memberNotes!),
              if (booking.rejectionReason?.isNotEmpty == true)
                _DetailRow('Lý do từ chối', booking.rejectionReason!),
              if (booking.cancelReason?.isNotEmpty == true)
                _DetailRow('Lý do hủy', booking.cancelReason!),
            ],
          );
        },
      ),
    );
  }
}

class _DetailRow extends StatelessWidget {
  const _DetailRow(this.label, this.value);

  final String label;
  final String value;

  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsets.only(bottom: 12),
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(label, style: Theme.of(context).textTheme.labelMedium),
        const SizedBox(height: 4),
        Text(value, style: Theme.of(context).textTheme.bodyLarge),
      ],
    ),
  );
}
