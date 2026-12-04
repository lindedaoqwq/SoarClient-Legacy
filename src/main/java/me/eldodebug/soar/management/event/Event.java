package me.eldodebug.soar.management.event;

import java.lang.reflect.InvocationTargetException;

import me.eldodebug.soar.Soar;

public abstract class Event {

	private boolean cancelled;

	public Event call() {
		this.cancelled = false;
		Event.call(this);
		return this;
	}

	public boolean isCancelled() {
		return this.cancelled;
	}

	public void setCancelled(boolean cancelled) {
		this.cancelled = cancelled;
	}

	private static void call(Event event) {
		
		Soar instance = Soar.getInstance();
		EventManager eventManager = instance.getEventManager();
		ArrayHelper<Data> dataList = eventManager.get(event.getClass());
		
		if (dataList != null) {
			// Index loop instead of the allocating Iterator of ArrayHelper.
			// ArrayHelper creates its backing store as Object[] (generic array
			// creation), so the result must stay typed as Object[]: assigning
			// it to Data[] inserts a checkcast that throws ClassCastException
			// at runtime.
			Object[] datas = dataList.array();
			for (int i = 0; i < datas.length; i++) {
				Data data = (Data) datas[i];
				if (data == null) {
					continue;
				}
				try {
					data.target.invoke(data.source, event);
				} catch (IllegalAccessException e) {
					e.printStackTrace();
				} catch (InvocationTargetException e) {
					e.printStackTrace();
				}
			}
		}
	}
}
