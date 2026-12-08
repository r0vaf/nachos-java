/* Task 2, Test 7 child: uses an invalid pointer and is killed. */
#include "syscall.h"

int main() {
    int *bad = (int *) 0x7FFFFFF0;
    *bad = 1;
    return 0;
}
