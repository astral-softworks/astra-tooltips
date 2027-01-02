package dev.astra.tooltips;

final class Spring {

    private static final float RATE = 1 / 34f;

    float value;
    private float velocity;

    void add(float amount) {
        value += amount;
    }

    void reset() {
        value = velocity = 0;
    }

    void update(float delta) {
        delta = Math.clamp(delta, 0, 50);
        float pull = (velocity + RATE * value) * delta;
        float keep = (float) Math.exp(-RATE * delta);
        velocity = (velocity - RATE * pull) * keep;
        value = (value + pull) * keep;
        if (Math.abs(value) < 0.5f && Math.abs(velocity) < 0.012f) reset();
    }
}
