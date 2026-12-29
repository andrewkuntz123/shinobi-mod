package dev.hollowmoon.entity;

/** The body of Hollowmaw, whether it is only remembered or really there. */
public interface MawBody {
	Hollowmaw.Act act();

	/** Seconds since the current act began, as this side saw it. */
	float actAge(float partial);

	/** One bit for every tail that has been cut. */
	default int severed() {
		return 0;
	}

	/** From 1 to 3. In the third its light turns red. */
	default int phase() {
		return 1;
	}
}
