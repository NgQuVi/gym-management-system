import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../auth/presentation/providers/auth_provider.dart';
import '../../data/gym_repository.dart';
import '../../domain/gym_models.dart';

final gymRepositoryProvider = Provider<GymRepository>((ref) {
  // All gym data is account-scoped. Watching the current account forces
  // cached bookings, notifications and profiles to be discarded when a
  // user logs out and another role logs in without refreshing the browser.
  ref.watch(authProvider.select((auth) => auth.value?.session?.user.id));
  return GymRepository(ref.watch(authRemoteDataSourceProvider));
});

final trainersProvider = FutureProvider<List<TrainerInfo>>(
  (ref) => ref.watch(gymRepositoryProvider).trainers(),
);

final trainerProfileProvider = FutureProvider<TrainerInfo>(
  (ref) => ref.watch(gymRepositoryProvider).trainerProfile(),
);

final memberBookingsProvider = FutureProvider<List<PtBooking>>(
  (ref) => ref.watch(gymRepositoryProvider).memberBookings(),
);

final trainerBookingsProvider = FutureProvider<List<PtBooking>>(
  (ref) => ref.watch(gymRepositoryProvider).trainerBookings(),
);

final trainerSlotsProvider = FutureProvider<List<AvailabilitySlot>>(
  (ref) => ref.watch(gymRepositoryProvider).myAvailability(),
);

final notificationsProvider = FutureProvider<List<AppNotification>>(
  (ref) => ref.watch(gymRepositoryProvider).notifications(),
);

final memberWorkoutHistoryProvider = FutureProvider<List<WorkoutLog>>(
  (ref) => ref.watch(gymRepositoryProvider).memberWorkoutHistory(),
);

final workoutLogProvider = FutureProvider.family<WorkoutLog, String>(
  (ref, bookingId) => ref.watch(gymRepositoryProvider).workout(bookingId),
);

final trainerAvailabilityProvider =
    FutureProvider.family<List<AvailabilitySlot>, String>(
      (ref, trainerId) =>
          ref.watch(gymRepositoryProvider).trainerAvailability(trainerId),
    );

void refreshGymData(WidgetRef ref) {
  ref.invalidate(memberBookingsProvider);
  ref.invalidate(trainerBookingsProvider);
  ref.invalidate(trainerSlotsProvider);
  ref.invalidate(notificationsProvider);
  ref.invalidate(trainersProvider);
  ref.invalidate(memberWorkoutHistoryProvider);
}
