/* Task 2, Test 8 child: writes into its own .text section. */
#include "syscall.h"

int main() {
    int *code = (int *) main;
    *code = 0;
    return 0;
}
