/* Task 2, Test 3: child fills a global array with its own value, waits,
 * then checks it. Exit status 0 = unchanged, 1 = changed. */
#include "syscall.h"
#include "stdlib.h"

#define SIZE 2048
int array[SIZE];

int main(int argc, char *argv[]) {
    int value = atoi(argv[1]);
    int i;
    volatile int spin;

    for (i = 0; i < SIZE; i++)
        array[i] = value;

    for (spin = 0; spin < 200000; spin++)
        ;

    for (i = 0; i < SIZE; i++)
        if (array[i] != value)
            exit(1);
    exit(0);
}
