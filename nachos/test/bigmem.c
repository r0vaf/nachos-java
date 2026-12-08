/* Task 2, Test 5 child: global array bigger than physical memory (64 KB). */
#include "syscall.h"

char big[70 * 1024];

int main() {
    big[0] = 1;
    return 0;
}
