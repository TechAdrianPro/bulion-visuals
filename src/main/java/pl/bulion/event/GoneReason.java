package pl.bulion.event;

/** Dlaczego śledzony cel zniknął. */
public enum GoneReason {
	/** Życie spadło do zera. */
	DEATH,
	/** Encja zniknęła ze świata (np. wyszła poza zasięg, stała się niewidzialnym duchem na serwerze). */
	DESPAWN
}
