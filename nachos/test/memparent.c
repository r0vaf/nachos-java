/* Task 2, Test 3: no overlap between processes. */
#include "syscall.h"
#include "stdio.h"

int main() {
    char *args1[] = { "memchild.coff", "1" };
    char *args2[] = { "memchild.coff", "2" };
    int status1 = -1, status2 = -1;

    int pid1 = exec("memchild.coff", 2, args1);
    int pid2 = exec("memchild.coff", 2, args2);
    if (pid1 < 0 || pid2 < 0) {
        printf("memparent: exec failed\n");
        return 1;
    }
    join(pid1, &status1);
    join(pid2, &status2);

    printf("child 1: %s\n", status1 == 0 ? "array unchanged" : "ARRAY CHANGED");
    printf("child 2: %s\n", status2 == 0 ? "array unchanged" : "ARRAY CHANGED");
    return 0;
}
