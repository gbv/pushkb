package com.k_int.pushKb.crud;

import java.util.UUID;

public interface HasWithId<T> {
	T withId(UUID id);

	UUID id();
}
