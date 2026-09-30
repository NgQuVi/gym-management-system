import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../../core/theme/app_theme.dart';
import '../../domain/gym_models.dart';
import '../providers/gym_providers.dart';
import '../widgets/gym_widgets.dart';

class TrainerAvailabilityPage extends ConsumerWidget {
  const TrainerAvailabilityPage({super.key});
  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final slots = ref.watch(trainerSlotsProvider);
    return RefreshIndicator(
      onRefresh: () => ref.refresh(trainerSlotsProvider.future),
      child: ListView(
        padding: const EdgeInsets.fromLTRB(14, 18, 14, 100),
        children: [
          SectionTitle(
            'Lịch khả dụng',
            action: FilledButton.icon(
              onPressed: () => _createSchedule(context, ref),
              icon: const Icon(Icons.add, size: 18),
              label: const Text('Tạo lịch'),
            ),
          ),
          const SizedBox(height: 5),
          const Text(
            'Tạo lịch lặp tuần và quản lý từng khung giờ 60 phút',
            style: TextStyle(fontSize: 12, color: Color(0xFF73798B)),
          ),
          const SizedBox(height: 15),
          slots.when(
            loading: () => const SizedBox(height: 300, child: LoadingOrError()),
            error: (error, _) => SizedBox(
              height: 300,
              child: LoadingOrError(
                error: error,
                onRetry: () => ref.invalidate(trainerSlotsProvider),
              ),
            ),
            data: (items) {
              if (items.isEmpty) {
                return const EmptyState(
                  icon: Icons.event_available_outlined,
                  message: 'Bạn chưa tạo lịch khả dụng',
                );
              }
              final groups = <String, List<AvailabilitySlot>>{};
              for (final item in items) {
                groups
                    .putIfAbsent(formatDate(item.startAt), () => [])
                    .add(item);
              }
              return Column(
                children: groups.entries
                    .map(
                      (entry) => _DaySlots(date: entry.key, slots: entry.value),
                    )
                    .toList(),
              );
            },
          ),
        ],
      ),
    );
  }

  Future<void> _createSchedule(BuildContext context, WidgetRef ref) async {
    final result = await showModalBottomSheet<_RecurringValue>(
      context: context,
      isScrollControlled: true,
      backgroundColor: AppTheme.background,
      builder: (_) => const _RecurringForm(),
    );
    if (result == null || !context.mounted) return;
    try {
      await ref
          .read(gymRepositoryProvider)
          .createRecurringAvailability(
            startDate: result.startDate,
            endDate: result.endDate,
            weekdays: result.weekdays,
            startHour: result.start.hour,
            startMinute: result.start.minute,
            endHour: result.end.hour,
            endMinute: result.end.minute,
          );
      ref.invalidate(trainerSlotsProvider);
      if (context.mounted) {
        showMessage(context, 'Đã tạo lịch khả dụng lặp hàng tuần');
      }
    } catch (error) {
      if (context.mounted) {
        showMessage(context, friendlyError(error), error: true);
      }
    }
  }
}

class _DaySlots extends ConsumerWidget {
  const _DaySlots({required this.date, required this.slots});
  final String date;
  final List<AvailabilitySlot> slots;
  @override
  Widget build(BuildContext context, WidgetRef ref) => Container(
    margin: const EdgeInsets.only(bottom: 11),
    padding: const EdgeInsets.all(13),
    decoration: BoxDecoration(
      color: Colors.white,
      borderRadius: BorderRadius.circular(14),
      boxShadow: const [BoxShadow(color: Color(0x0D000000), blurRadius: 8)],
    ),
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(date, style: const TextStyle(fontWeight: FontWeight.w800)),
        const SizedBox(height: 10),
        ...slots.map(
          (slot) => ListTile(
            contentPadding: EdgeInsets.zero,
            dense: true,
            leading: Container(
              width: 38,
              height: 38,
              decoration: BoxDecoration(
                color: _statusColor(slot.status).withValues(alpha: .1),
                borderRadius: BorderRadius.circular(10),
              ),
              child: Icon(
                Icons.schedule,
                color: _statusColor(slot.status),
                size: 19,
              ),
            ),
            title: Text(
              '${formatTime(slot.startAt)} - ${formatTime(slot.endAt)}',
              style: const TextStyle(fontWeight: FontWeight.w700),
            ),
            subtitle: Text(
              _slotLabel(slot.status),
              style: TextStyle(fontSize: 10, color: _statusColor(slot.status)),
            ),
            trailing: PopupMenuButton<String>(
              onSelected: (action) => _perform(context, ref, slot, action),
              itemBuilder: (_) => [
                if (slot.status != 'RESERVED')
                  const PopupMenuItem(
                    value: 'edit',
                    child: Text('Chỉnh sửa giờ'),
                  ),
                if (slot.status == 'AVAILABLE')
                  const PopupMenuItem(
                    value: 'block',
                    child: Text('Đánh dấu bận'),
                  ),
                if (slot.status == 'BLOCKED')
                  const PopupMenuItem(
                    value: 'reopen',
                    child: Text('Mở lại lịch'),
                  ),
                if (slot.status != 'RESERVED')
                  const PopupMenuItem(
                    value: 'delete',
                    child: Text('Xóa khung giờ'),
                  ),
              ],
            ),
          ),
        ),
      ],
    ),
  );

  Future<void> _perform(
    BuildContext context,
    WidgetRef ref,
    AvailabilitySlot slot,
    String action,
  ) async {
    try {
      final repo = ref.read(gymRepositoryProvider);
      if (action == 'edit') {
        final date = await showDatePicker(
          context: context,
          initialDate: slot.startAt,
          firstDate: DateTime.now(),
          lastDate: DateTime.now().add(const Duration(days: 365)),
        );
        if (date == null || !context.mounted) return;
        final time = await showTimePicker(
          context: context,
          initialTime: TimeOfDay.fromDateTime(slot.startAt),
        );
        if (time == null) return;
        await repo.updateSlot(
          slot.id,
          DateTime(date.year, date.month, date.day, time.hour, time.minute),
        );
      } else if (action == 'block') {
        await repo.blockSlot(slot.id);
      } else if (action == 'reopen') {
        await repo.reopenSlot(slot.id);
      } else if (action == 'delete') {
        await repo.deleteSlot(slot.id);
      }
      ref.invalidate(trainerSlotsProvider);
      if (context.mounted) showMessage(context, 'Đã cập nhật lịch khả dụng');
    } catch (error) {
      if (context.mounted) {
        showMessage(context, friendlyError(error), error: true);
      }
    }
  }
}

class _RecurringValue {
  const _RecurringValue(
    this.startDate,
    this.endDate,
    this.weekdays,
    this.start,
    this.end,
  );
  final DateTime startDate;
  final DateTime endDate;
  final List<int> weekdays;
  final TimeOfDay start;
  final TimeOfDay end;
}

class _RecurringForm extends StatefulWidget {
  const _RecurringForm();
  @override
  State<_RecurringForm> createState() => _RecurringFormState();
}

class _RecurringFormState extends State<_RecurringForm> {
  DateTime startDate = DateTime.now().add(const Duration(days: 1));
  DateTime endDate = DateTime.now().add(const Duration(days: 30));
  TimeOfDay start = const TimeOfDay(hour: 7, minute: 0);
  TimeOfDay end = const TimeOfDay(hour: 11, minute: 0);
  final selected = <int>{1, 3, 5};
  static const labels = ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN'];

  @override
  Widget build(BuildContext context) => Padding(
    padding: EdgeInsets.fromLTRB(
      18,
      18,
      18,
      MediaQuery.viewInsetsOf(context).bottom + 22,
    ),
    child: SafeArea(
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text(
            'Tạo lịch lặp hàng tuần',
            style: TextStyle(fontSize: 20, fontWeight: FontWeight.w800),
          ),
          const SizedBox(height: 18),
          const Text(
            'Ngày áp dụng',
            style: TextStyle(fontWeight: FontWeight.w700),
          ),
          const SizedBox(height: 8),
          Row(
            children: [
              Expanded(
                child: _PickerButton(
                  label: 'Từ ${formatDate(startDate)}',
                  onTap: () => _pickDate(true),
                ),
              ),
              const SizedBox(width: 9),
              Expanded(
                child: _PickerButton(
                  label: 'Đến ${formatDate(endDate)}',
                  onTap: () => _pickDate(false),
                ),
              ),
            ],
          ),
          const SizedBox(height: 16),
          const Text(
            'Ngày trong tuần',
            style: TextStyle(fontWeight: FontWeight.w700),
          ),
          const SizedBox(height: 8),
          Wrap(
            spacing: 7,
            children: List.generate(
              7,
              (index) => FilterChip(
                label: Text(labels[index]),
                selected: selected.contains(index + 1),
                onSelected: (value) => setState(
                  () => value
                      ? selected.add(index + 1)
                      : selected.remove(index + 1),
                ),
              ),
            ),
          ),
          const SizedBox(height: 16),
          const Text(
            'Khung giờ',
            style: TextStyle(fontWeight: FontWeight.w700),
          ),
          const SizedBox(height: 8),
          Row(
            children: [
              Expanded(
                child: _PickerButton(
                  label: 'Từ ${start.format(context)}',
                  onTap: () => _pickTime(true),
                ),
              ),
              const SizedBox(width: 9),
              Expanded(
                child: _PickerButton(
                  label: 'Đến ${end.format(context)}',
                  onTap: () => _pickTime(false),
                ),
              ),
            ],
          ),
          const SizedBox(height: 20),
          SizedBox(
            width: double.infinity,
            child: FilledButton(
              onPressed: selected.isEmpty
                  ? null
                  : () {
                      final startMinutes = start.hour * 60 + start.minute;
                      final endMinutes = end.hour * 60 + end.minute;
                      if (endMinutes <= startMinutes ||
                          (endMinutes - startMinutes) % 60 != 0) {
                        ScaffoldMessenger.of(context).showSnackBar(
                          const SnackBar(
                            content: Text(
                              'Khoảng giờ phải chia hết thành các slot 60 phút',
                            ),
                          ),
                        );
                        return;
                      }
                      Navigator.pop(
                        context,
                        _RecurringValue(
                          startDate,
                          endDate,
                          selected.toList()..sort(),
                          start,
                          end,
                        ),
                      );
                    },
              child: const Text('Tạo lịch khả dụng'),
            ),
          ),
        ],
      ),
    ),
  );

  Future<void> _pickDate(bool isStart) async {
    final value = await showDatePicker(
      context: context,
      initialDate: isStart ? startDate : endDate,
      firstDate: DateTime.now(),
      lastDate: DateTime.now().add(const Duration(days: 365)),
    );
    if (value != null) {
      setState(() {
        if (isStart) {
          startDate = value;
          if (endDate.isBefore(value)) endDate = value;
        } else {
          endDate = value;
        }
      });
    }
  }

  Future<void> _pickTime(bool isStart) async {
    final value = await showTimePicker(
      context: context,
      initialTime: isStart ? start : end,
    );
    if (value != null) {
      setState(() {
        if (isStart) {
          start = value;
        } else {
          end = value;
        }
      });
    }
  }
}

class _PickerButton extends StatelessWidget {
  const _PickerButton({required this.label, required this.onTap});
  final String label;
  final VoidCallback onTap;
  @override
  Widget build(BuildContext context) => OutlinedButton.icon(
    onPressed: onTap,
    icon: const Icon(Icons.event_outlined, size: 17),
    label: Text(label),
  );
}

Color _statusColor(String value) => switch (value) {
  'AVAILABLE' => const Color(0xFF159A63),
  'RESERVED' => const Color(0xFFE08A16),
  _ => const Color(0xFF73798B),
};
String _slotLabel(String value) => switch (value) {
  'AVAILABLE' => 'Khả dụng',
  'RESERVED' => 'Đang giữ/đã đặt',
  _ => 'Đang khóa',
};
