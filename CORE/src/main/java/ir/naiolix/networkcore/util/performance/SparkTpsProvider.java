package ir.naiolix.networkcore.util.performance;

import org.bukkit.Bukkit;

import java.lang.reflect.Method;
import java.util.OptionalDouble;

public final class SparkTpsProvider {

    public OptionalDouble currentTps() {
        if (!Bukkit.getPluginManager().isPluginEnabled("spark")) {
            return OptionalDouble.empty();
        }

        try {
            Class<?> provider = Class.forName("me.lucko.spark.api.SparkProvider");
            Object spark = provider.getMethod("get").invoke(null);
            Object statistic = spark.getClass().getMethod("tps").invoke(spark);

            if (statistic == null) {
                return OptionalDouble.empty();
            }

            Method poll = statistic.getClass().getMethod("poll");
            Object value = poll.invoke(statistic);

            if (value instanceof double[] samples && samples.length > 0) {
                return OptionalDouble.of(samples[0]);
            }
        } catch (ReflectiveOperationException exception) {
            return OptionalDouble.empty();
        }

        return OptionalDouble.empty();
    }
}
