#include "syscall.h"

int main(void)
{
    char *args[] = { "task3_args_child.coff", "alpha", "", "two words" };
    int status = -1;
    int pid = exec(args[0], 4, args);

    /* Do useful work after launch. Use the scheduler trace to check exit order. */
    if (pid <= 0)
        return 1;
    if (join(pid, &status) != 1 || status != 42)
        return 2;
    return 43;
}
