package dev.astra.tooltips;

final class Spring {

    private static final float RATE = 1 / 34f;

    float value;
    private float speed;

    void push(float amount) {
        value += amount;
    }

    void stop() {
        value = speed = 0;
    }

    void step(float delta) {
        delta = Math.clamp(delta, 0, 50);
        float pull = (speed + RATE * value) * delta;
        float keep = (float) Math.exp(-RATE * delta);
        speed = (speed - RATE * pull) * keep;
        value = (value + pull) * keep;
        if (Math.abs(value) < 0.12f && Math.abs(speed) < 0.004f) stop();
    }
}
