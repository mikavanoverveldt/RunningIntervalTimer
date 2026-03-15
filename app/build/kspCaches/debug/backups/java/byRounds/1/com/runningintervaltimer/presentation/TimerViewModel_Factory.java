package com.runningintervaltimer.presentation;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class TimerViewModel_Factory implements Factory<TimerViewModel> {
  private final Provider<Context> contextProvider;

  public TimerViewModel_Factory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public TimerViewModel get() {
    return newInstance(contextProvider.get());
  }

  public static TimerViewModel_Factory create(Provider<Context> contextProvider) {
    return new TimerViewModel_Factory(contextProvider);
  }

  public static TimerViewModel newInstance(Context context) {
    return new TimerViewModel(context);
  }
}
