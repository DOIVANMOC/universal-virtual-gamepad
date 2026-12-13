/* In ra kích thước/offset/giá trị enum thật của linux/uhid.h để đối chiếu với core-hid/Uhid.kt.
 * Chạy: tools/gen_uhid_abi.sh  ->  tools/uhid_abi.txt  (SelfTest tự đọc file này nếu có). */
#include <stdio.h>
#include <stddef.h>
#include <linux/uhid.h>
#include <linux/input.h>
#include <linux/input-event-codes.h>
#define OFF(name, member) printf("OFF_" name "=%zu\n", offsetof(struct uhid_event, member))
#define VAL(name) printf(#name "=%d\n", (int)(name))
int main(void) {
  printf("EVENT_SIZE=%zu\n", sizeof(struct uhid_event));
  OFF("create2_name", u.create2.name);   OFF("create2_phys", u.create2.phys);
  OFF("create2_uniq", u.create2.uniq);   OFF("create2_rd_size", u.create2.rd_size);
  OFF("create2_bus", u.create2.bus);     OFF("create2_vendor", u.create2.vendor);
  OFF("create2_product", u.create2.product); OFF("create2_version", u.create2.version);
  OFF("create2_country", u.create2.country); OFF("create2_rd_data", u.create2.rd_data);
  OFF("input2_size", u.input2.size);     OFF("input2_data", u.input2.data);
  OFF("get_report_id", u.get_report.id);
  OFF("get_report_reply_id", u.get_report_reply.id);
  OFF("get_report_reply_err", u.get_report_reply.err);
  OFF("get_report_reply_size", u.get_report_reply.size);
  OFF("set_report_id", u.set_report.id);
  OFF("set_report_reply_id", u.set_report_reply.id);
  OFF("set_report_reply_err", u.set_report_reply.err);
  VAL(UHID_DESTROY); VAL(UHID_START); VAL(UHID_STOP); VAL(UHID_OPEN); VAL(UHID_CLOSE);
  VAL(UHID_OUTPUT); VAL(UHID_GET_REPORT); VAL(UHID_GET_REPORT_REPLY); VAL(UHID_CREATE2);
  VAL(UHID_INPUT2); VAL(UHID_SET_REPORT); VAL(UHID_SET_REPORT_REPLY); VAL(UHID_DATA_MAX);
  VAL(BUS_USB);
  printf("BTN_SOUTH=%d\nBTN_EAST=%d\nBTN_NORTH=%d\nBTN_WEST=%d\nBTN_TL=%d\nBTN_TR=%d\nBTN_TL2=%d\nBTN_TR2=%d\n"
         "BTN_SELECT=%d\nBTN_START=%d\nBTN_MODE=%d\nBTN_THUMBL=%d\nBTN_THUMBR=%d\n",
         BTN_SOUTH, BTN_EAST, BTN_NORTH, BTN_WEST, BTN_TL, BTN_TR, BTN_TL2, BTN_TR2,
         BTN_SELECT, BTN_START, BTN_MODE, BTN_THUMBL, BTN_THUMBR);
  return 0;
}
