unit Rei_38;

interface

uses
  Windows, Messages, SysUtils, Classes, Graphics, Controls, Forms, Dialogs,
  Menus, ExtCtrls, StdCtrls;

type
  TRei40_38 = class(TForm)
    Timer1: TTimer;
    MainMenu1: TMainMenu;
    Panel1: TPanel;
    Panel2: TPanel;
    Memo1: TMemo;
    RadioGroup1: TRadioGroup;
    RadioGroup2: TRadioGroup;
    RadioGroup3: TRadioGroup;
    Edit1: TEdit;
    Edit2: TEdit;
    Button1: TButton;
    Button2: TButton;
    procedure FormCreate(Sender: TObject);
    procedure Timer1Timer(Sender: TObject);
    procedure Button1Click(Sender: TObject);
    procedure Button2Click(Sender: TObject);
    procedure Citem(Sender: TObject);
    procedure Sitem(Sender: TObject);
  private
    { Private  }
    procedure InitData;
    procedure Speak(SpData: string; AddM: ShortInt);
  public
    { Public  }
  end;

var
  Rei40_38: TRei40_38;
  //  定义各种变量类型（Byte、Word、ShortInt、Integer、数组）
  TM: Byte;
  Price: Word;
  Mood, Qitem: ShortInt;
  Gold: Integer = 10000;
  R1Data: array[0..5] of string = (
  '打招呼', '微笑', '考虑', '抱怨', '杀价', '购买'   );
  R2Data: array[0..9] of string = (
  '强者的剑', '穆塔的剑', '大板剑', '竹刀', '药草', '龙的盾', '盔甲', '复活卷轴', '天狗草', '太阳戒指'
  );
  Plist: array[0..9] of Word = (
    1500, 2500, 3800, 300, 22000, 1800, 5000, 2000, 900, 2200
  );
  Sold: array[0..9] of Word;
  Deed: array[0..4] of Byte;
  Spk0: array[0..5] of string;
  Spk1: array[0..3] of string;
  Spk2: array[0..2] of string;
  Spk3: array[0..3] of string;
  Spk4: array[0..3] of string;
  Spk5: array[0..4] of string;

implementation

{$R *.DFM}

procedure TRei40_38.FormCreate(Sender: TObject);
var
  //  定义局部变量
  n: Byte;
begin
  //  将各种参数作初始设定
  Rei40_38.Height := 480;
  Rei40_38.Width := 640;
  Panel1.Height := 345;
  Panel1.Left := 0;
  Panel1.Top := 0;
  Panel1.Width := 361;
  Panel2.Height := 454;
  Panel2.Left := 376;
  Panel2.Top := 0;
  Panel2.Width := 256;
  Button1.Height := 50;
  Button1.Left := 104;
  Button1.Top := 376;
  Button1.Width := 115;
  Button2.Height := 50;
  Button2.Left := 16;
  Button2.Top := 242;
  Button2.Width := 81;
  Edit1.Height := 23;
  Edit1.Left := 112;
  Edit1.Top := 252;
  Edit1.Width := 137;
  Edit2.Height := 23;
  Edit2.Left := 264;
  Edit2.Top := 160;
  Edit2.Width := 73;
  Memo1.Height := 140;
  Memo1.Left := 1;
  Memo1.Top := 1;
  Memo1.Width := 359;
  RadioGroup1.Height := 216;
  RadioGroup1.Left := 1;
  RadioGroup1.Top := 1;
  RadioGroup1.Width := 254;
  RadioGroup2.Height := 136;
  RadioGroup2.Left := 1;
  RadioGroup2.Top := 208;
  RadioGroup2.Width := 359;
  RadioGroup3.Height := 136;
  RadioGroup3.Left := 1;
  RadioGroup3.Top := 317;
  RadioGroup3.Width := 254;
  for n := 0 to 5 do
    RadioGroup1.Items.add(R1Data[n]);
  for n := 0 to 9 do
    RadioGroup2.Items.add(R2Data[n] + ' ' + IntToStr(Plist[n]));
  InitData;
  Spk0[0] := '哦！很高兴能有你的回音';
  Spk0[1] := '打招呼应该是在一见面时及要离开时打';
  Spk0[2] := '要回去了吗？';
  Spk0[3] := '要回去还跟我道別，服了你了，你去拿吧！';
  Spk0[4] := '这药草是生的。即使吃了，根也绝对不能丟掉！';
  Spk0[5] := '那还要再来哦。下次会算你便宜一点...！';
  Spk1[0] := '又不招呼，还笑...';
  Spk1[1] := '我最经不起人家笑';
  Spk1[2] := '不要再笑了';
  Spk1[3] := '你要笑到什么时候';
  Spk2[0] := '你摆这种表情，我也很为难';
  Spk2[1] := '你是不是要买？';
  Spk2[2] := '不要考虑了，快决定吧！';
  Spk3[0] := '又不买东西，少在那里嫌东嫌西！';
  Spk3[1] := '什么，这东西你不满意。那我用原价买回来。';
  Spk3[2] := '还嫌贵啊！';
  Spk3[3] := '你一直抱怨，我快受不了了！';
  Spk4[0] := '到底要便宜多少你才满意...';
  Spk4[1] := '好吧，算你';
  Spk4[2] := '不管你说几遍算便宜一点，结果还是一样...';
  Spk4[3] := '没办法再减下去了';
  Spk5[0] := '我不跟钱老大商量一下的话...';
  Spk5[1] := '你到底想买什麽？';
  Spk5[2] := '这个你不是有了吗？不要浪费哦！';
  Spk5[3] := '他是冤大头哦。被人听到的话...';
  Spk5[4] := '谢谢！';
end;

procedure TRei40_38.Timer1Timer(Sender: TObject);
begin
  //  显示各种信息
  Edit1.Text := '持有金额：' + IntToStr(Gold);
  Edit2.Text := ' ' + IntToStr(Mood);
  TM := TM + 1;
  If TM > 120 then
  begin
    TM := 0;
    Memo1.Lines.clear;
  end;
end;

procedure TRei40_38.InitData;
var
  //  定义局部变量
  n: Byte;
begin
  //  将各种参数作初始设定
  Memo1.Lines.clear;
  Memo1.Lines.add('欢迎光临 ');
  RadioGroup1.ItemIndex := -1;
  RadioGroup2.ItemIndex := -1;
  RadioGroup3.Items.clear;
  Mood := 50;
  Gold := 10000;
  Qitem := -1;
  for n := 0 to 9 do
    Sold[n] := 0;
  for n := 0 to 4 do
    Deed[n] := 0;
  TM := 0;
end;

procedure TRei40_38.Button1Click(Sender: TObject);
begin
  //  重来(Reset)
  InitData;
end;

procedure TRei40_38.Button2Click(Sender: TObject);
var
  n: Byte;
begin
  //  决定行动之后
  if Deed[0] >= 4 then
  begin
    Speak(Spk0[Deed[0]], 0);
    Deed[0] := 4 + (Deed[0] + 1) and 1;
  end
  else begin
    case RadioGroup1.ItemIndex of
       //  打招呼
      0: begin
        if Deed[0] = 0 then
        begin
          Speak(Spk0[0], 20);
          Deed[0] := 1;
        end
        else if RadioGroup3.Items.Count = 9 then
        begin
          Speak(Spk0[3], 0);
          Deed[0] := 4;
          RadioGroup3.Items.add('药草 ');
        end
        else begin
          Speak(Spk0[Deed[0]], 0);
          if Deed[0] < 2 then
            Deed[0] := Deed[0] + 1;
        end;
      end;
      //  微笑
      1: begin
        if Deed[0] = 0 then
        begin
          Speak(Spk1[0], 0);
          Deed[0] := 1;
          Deed[1] := 1;
        end
        else begin
          Deed[4] := 0;
          if (Qitem >= 0) and (Price <= Plist[Qitem] div 2) then
            Deed[1] := 3;
          if (Deed[1] = 1) and (Random(3) = 0) then
            Deed[1] := 2;
          case Deed[1] of
            0, 1: begin
              Speak(Spk1[1], 4);
              Deed[1] := Deed[1] + 1;
              Deed[4] := 0;
            end;
            2: begin
              Speak(Spk1[2], 0);
              Deed[1] := 3;
              Deed[4] := Random(2);
            end;
            3: begin
              Speak(Spk1[3], -1);
            end;
          end;
        end;
      end;
      //  考虑
      2: begin
        if Deed[0] = 0 then
          Deed[0] := 1;
        if (Qitem >= 0) and (Price <= Plist[Qitem] div 2) then
          Deed[2] := 2;
        case Deed[2] of
          0: begin
            Speak(Spk2[0], -2);
            Deed[2] := 1;
            Deed[4] := 0;
          end;
          1: begin
            Speak(Spk2[1], 8);
            Deed[2] := 2;
            Deed[4] := 0;
          end;
          2: Speak(Spk2[2], 0);
        end;
      end;
      //  抱怨
      3: begin
        if Deed[0] = 0 then
          Deed[0] := 1;
        if RadioGroup3.Items.Count = 0 then
          Speak(Spk3[0], -5)
        else if RadioGroup3.ItemIndex <> -1 then
        begin
          Speak(Spk3[1], -20);
          n := 0;
          while
            R2Data[n] <> RadioGroup3.Items.Strings[RadioGroup3.ItemIndex] do
              n := n + 1;
          Gold := Gold + Sold[n];
          Sold[n] := 0;
          RadioGroup3.Items.delete(RadioGroup3.ItemIndex);
        end
        else if Deed[3] = 0 then
        begin
          Speak(Spk3[2], 7);
          Deed[3] := 1;
          Deed[4] := 0;
        end
        else
          Speak(Spk3[3], -4);
      end;
      //  杀价
      4: begin
        if Deed[0] = 0 then
          Deed[0] := 1;
        if Qitem < 0 then
          Speak(Spk4[0], 0)
        else begin
          if Price <= Plist[Qitem] div 2 then
            Deed[4] := 2;
          case Deed[4] of
            0: if Mood > 50 then
              begin
                Price := Price - Plist[Qitem] div 10;
                Speak(Spk4[1] + IntToStr(Price) + '个金币 ', -5);
                Deed[1] := 1;
                Deed[2] := 1 + Random(2);
                Deed[4] := 1;
              end
              else
                Speak(Spk4[3], 0);
            1: begin
              Speak(Spk4[2], 0);
              Deed[1] := 1;
              Deed[2] := 0;
            end;
            2: Speak(Spk4[3], 0);
          end;
        end;
      end;
      //  购买
      5: begin
        if Deed[0] = 0 then
          Deed[0] := 1;
        if Gold < Price then
          Speak(Spk5[0], 0)
        else if Qitem < 0 then
          Speak(Spk5[1], 0)
        else if Sold[Qitem] <> 0 then
          Speak(Spk5[2], 0)
        else begin
          if Price > Plist[Qitem] div 2 then
            Speak(Spk5[3], 20)
          else
            Speak(Spk5[4], 10);
          Gold := Gold - Price;
          Sold[Qitem] := Price;
          Deed[1] := 1;
          Deed[2] := 0;
          Deed[3] := 0;
          Deed[4] := 0;
          RadioGroup3.Items.add(R2Data[Qitem]);
          Qitem := -1;
          RadioGroup2.ItemIndex := -1;
        end;
      end;
    end;
  end;
end;

procedure TRei40_38.Speak(SpData: string; AddM: ShortInt);
begin
  //  商店老板的谈话与心境
  Memo1.Lines.clear;
  Memo1.Lines.add(SpData);
  Mood := Mood + AddM;
  if Mood < 0 then
    Mood := 0
  else if Mood > 100 then
    Mood := 100;
  TM := 0;
end;

procedure TRei40_38.Citem(Sender: TObject);
begin
  //  商品的指定
  if Deed[0] = 0 then
    Deed[0] := 1;
  if (Qitem <> RadioGroup2.ItemIndex) and (RadioGroup3.Items.Count <> 10) then
  begin
    if Qitem = -1 then
      Speak('嗯... ', 2)
    else if Qitem = -2 then
      Speak('这个... ', 0)
    else
      Speak('什么！你不要' + R2Data[Qitem] + '...', -2);
    Qitem := RadioGroup2.ItemIndex;
    Price := Plist[Qitem];
    Deed[1] := 1;
    Deed[2] := 0;
    Deed[3] := 0;
    Deed[4] := 0;
    RadioGroup3.ItemIndex := -1;
  end;
end;

procedure TRei40_38.Sitem(Sender: TObject);
begin
//  持有物品的指定
  if Deed[0] = 0 then
    Deed[0] := 1;
  if RadioGroup3.Items.Count <> 10 then
  begin
    Speak('你把刚买的东西拿出来要干嘛？', 0);
    Qitem := -2;
    RadioGroup2.ItemIndex := -1;
    Deed[1] := 1;
    Deed[2] := 0;
    Deed[3] := 0;
    Deed[4] := 0;
  end;
end;

end.
