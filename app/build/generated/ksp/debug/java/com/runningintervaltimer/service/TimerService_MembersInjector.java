package com.runningintervaltimer.service;

import android.app.NotificationManager;
import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.QualifierMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@QualifierMetadata
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation"
})
public final class TimerService_MembersInjector implements MembersInjector<TimerService> {
  private final Provider<NotificationManager> notificationManagerProvider;

  public TimerService_MembersInjector(Provider<NotificationManager> notificationManagerProvider) {
    this.notificationManagerProvider = notificationManagerProvider;
  }

  public static MembersInjector<TimerService> create(
      Provider<NotificationManager> notificationManagerProvider) {
    return new TimerService_MembersInjector(notificationManagerProvider);
  }

  @Override
  public void injectMembers(TimerService instance) {
    injectNotificationManager(instance, notificationManagerProvider.get());
  }

  @InjectedFieldSignature("com.runningintervaltimer.service.TimerService.notificationManager")
  public static void injectNotificationManager(TimerService instance,
      NotificationManager notificationManager) {
    instance.notificationManager = notificationManager;
  }
}
