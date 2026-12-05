package dev.yoner.boticaria.testutil;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Utilidad para leer de forma síncrona el valor de un LiveData en pruebas unitarias. */
public final class LiveDataTestUtil {

    private LiveDataTestUtil() {
    }

    /** Observa el LiveData hasta 2 segundos y retorna el valor recibido o falla. */
    public static <T> T getOrAwaitValue(LiveData<T> liveData) {
        final AtomicReference<T> data = new AtomicReference<>();
        final CountDownLatch latch = new CountDownLatch(1);
        final Observer<T> observer = new Observer<T>() {
            @Override
            public void onChanged(T value) {
                data.set(value);
                latch.countDown();
            }
        };
        liveData.observeForever(observer);
        try {
            if (!latch.await(2, TimeUnit.SECONDS)) {
                throw new AssertionError("LiveData no emitió ningún valor en 2 segundos.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Espera interrumpida al observar LiveData.", e);
        } finally {
            liveData.removeObserver(observer);
        }
        return data.get();
    }
}
