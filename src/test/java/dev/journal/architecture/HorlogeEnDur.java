package dev.journal.architecture;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaMethodCall;

/** Appels à {@code now()} des classes java.time sans {@code Clock} en paramètre (D-0009). */
final class HorlogeEnDur {

    static final DescribedPredicate<JavaMethodCall> APPEL_NOW_SANS_HORLOGE =
            DescribedPredicate.describe("now() de java.time sans Clock", appel ->
                    appel.getTarget().getName().equals("now")
                            && appel.getTargetOwner().getPackageName().equals("java.time")
                            && appel.getTarget().getRawParameterTypes().stream()
                                    .noneMatch(type -> type.isEquivalentTo(java.time.Clock.class)));

    private HorlogeEnDur() {
    }
}
