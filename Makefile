CC ?= gcc
CFLAGS ?= -O2 -Wall -Wextra

all: hello-world

hello-world: hello.c
	$(CC) $(CFLAGS) -o $@ $<

clean:
	rm -f hello-world

.PHONY: all clean
