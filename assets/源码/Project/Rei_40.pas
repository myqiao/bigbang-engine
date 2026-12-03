unit REI_40;

interface

uses
  Windows, Messages, SysUtils, Classes, Graphics, Controls, Forms, Dialogs,
  Menus, ExtCtrls, Buttons, StdCtrls, Clipbrd;

type
  TRei40_40 = class(TForm)
    Timer1: TTimer;
    MainMenu1: TMainMenu;
    Button1: TButton;
    Button2: TButton;
    Button3: TButton;
    BitBtn1: TBitBtn;
    BitBtn2: TBitBtn;
    BitBtn3: TBitBtn;
    BitBtn4: TBitBtn;
    Image1: TImage;
    Image2: TImage;
    Label1: TLabel;
    Label2: TLabel;
    Label3: TLabel;
    Edit1: TEdit;
    Edit2: TEdit;
    Edit3: TEdit;
    ScrollBar1: TScrollBar;
    procedure FormCreate(Sender: TObject);
    procedure FormClose(Sender: TObject; var Action: TCloseAction);
    procedure Timer1Timer(Sender: TObject);
    procedure Button1Click(Sender: TObject);
    procedure Button2Click(Sender: TObject);
    procedure Button3Click(Sender: TObject);
    procedure BitBtn1Click(Sender: TObject);
    procedure BitBtn2Click(Sender: TObject);
    procedure BitBtn3Click(Sender: TObject);
    procedure BitBtn4Click(Sender: TObject);
    procedure ScrollBar1Change(Sender: TObject);
  private
    { Private  }
  public
    { Public  }
  end;

var
  Rei40_40: TRei40_40;
  //  定义剪贴用的点阵图
  Pat_Bmap: TBitmap;
  //  定义各种变量类型（Byte、Word、Integer、Trect）
  Size, St, NowP, Fd: Byte;
  Pval: Word;
  X, Y: Integer;
  Rect_P, Rect_D: TRect;

implementation

{$R *.DFM}

procedure TRei40_40.FormCreate(Sender: TObject);
begin
  //  设定Form属性
  Rei40_40.Height := 480;
  Rei40_40.Width := 640;
  Image1.Left := 0;
  Image1.Top := Rei40_40.ClientHeight - 256;
  Image1.Height := 256;
  Image1.Width := Rei40_40.ClientWidth;
  Image2.Height := 128;
  Image2.Left := 400;
  Image2.Top := 40;
  Image2.Width := 128;
  Button1.Height := 30;
  Button1.Left := 33;
  Button1.Top := 24;
  Button1.Width := 90;
  Button2.Height := 30;
  Button2.Left := 33;
  Button2.Top := 80;
  Button2.Width := 90;
  Button3.Height := 30;
  Button3.Left := 33;
  Button3.Top := 136;
  Button3.Width := 90;
  BitBtn1.Height := 25;
  BitBtn1.Left := 193;
  BitBtn1.Top := 28;
  BitBtn1.Width := 33;
  BitBtn2.Height := 25;
  BitBtn2.Left := 320;
  BitBtn2.Top := 28;
  BitBtn2.Width := 33;
  BitBtn3.Height := 25;
  BitBtn3.Left := 193;
  BitBtn3.Top := 83;
  BitBtn3.Width := 33;
  BitBtn4.Height := 25;
  BitBtn4.Left := 320;
  BitBtn4.Top := 83;
  BitBtn4.Width := 33;
  Edit1.Height := 23;
  Edit1.Left := 248;
  Edit1.Top := 28;
  Edit1.Width := 50;
  Edit2.Height := 23;
  Edit2.Left := 248;
  Edit2.Top := 83;
  Edit2.Width := 50;
  Edit3.Height := 23;
  Edit3.Left := 248;
  Edit3.Top := 134;
  Edit3.Width := 50;
  Label1.Height := 20;
  Label1.Left := 248;
  Label1.Top := 8;
  Label1.Width := 52;
  Label2.Height := 20;
  Label2.Left := 248;
  Label2.Top := 63;
  Label2.Width := 65;
  Label3.Height := 20;
  Label3.Left := 248;
  Label3.Top := 114;
  Label3.Width := 65;
  ScrollBar1.Height := 16;
  ScrollBar1.Left := 193;
  ScrollBar1.Top := 168;
  ScrollBar1.Width := 160;
  //  储存剪贴用的点阵图
  Pat_Bmap := TBitmap.Create;
  Pat_Bmap.Width := 32 * 4;
  Pat_Bmap.Height := 32;
  //  变量的初始设定
  Size := 32;
  Pval := 4;
  St := 2;
  Fd := 0;
end;

procedure TRei40_40.Timer1Timer(Sender: TObject);
begin
  //  没有动画时
  if St = 0 then
  begin
    X := 0;
    Y := 0;
    Rect_P := Rect(0, 0, Size, Size);
    Rect_D := Rect(0, 0, Size, Size);
    if Fd = 1 then
      Rect_D := Rect(0, 0, Image2.Width, Image2.Height);
    Image2.Canvas.CopyMode := cmSrcCopy;
    Image2.Canvas.CopyRect(Rect_D, Pat_Bmap.Canvas, Rect_P);
    Edit1.Text := ' ' + IntToStr(Size);
    Edit2.Text := ' ' + IntToStr(Pval);
    Edit3.Text := ' ' + IntToStr(Timer1.Interval);
  end
  //  动画处理
  else if St = 1 then
  begin
    X := (NowP * Size) mod Pat_Bmap.Width;
    Y := (NowP * Size div Pat_Bmap.Width) * Size;
    if X + Size > Pat_Bmap.Width then
    begin
      X := 0;
      Y := Y + Size;
    end;
    if Y + Size > Pat_Bmap.Height then
      Y := 0;
    Rect_P := Rect(X, Y, X + Size, Y + Size);
    Rect_D := Rect(0, 0, Size, Size);
    if Fd = 1 then
      Rect_D := Rect(0, 0, Image2.Width, Image2.Height);
    Image2.Canvas.CopyMode := cmSrcCopy;
    Image2.Canvas.CopyRect(Rect_D, Pat_Bmap.Canvas, Rect_P);
    NowP := NowP + 1;
    if NowP >= Pval then
      NowP := 0;
  end
  //  图案显示部分的初始设定
  else begin
    Image1.Canvas.Brush.Color := clBlack;
    Rect_D := Rect(0, 0, Image1.Width, Image1.Height);
    Image1.Canvas.FillRect(Rect_D);
    Image1.Canvas.CopyMode := cmSrcCopy;
    Rect_P := Rect(0, 0, Pat_Bmap.Width, Pat_Bmap.Height);
    Image1.Canvas.CopyRect(Rect_P, Pat_Bmap.Canvas, Rect_P);
    Image2.Canvas.Brush.Color := clBlack;
    Rect_D := Rect(0, 0, Image2.Width, Image2.Height);
    Image2.Canvas.FillRect(Rect_D);
    St := 0;
  end;
end;

procedure TRei40_40.Button1Click(Sender: TObject);
begin
  //  将暂存在剪贴簿上的图形贴上
  if Clipboard.HasFormat(CF_BITMAP) then
  begin
    Pat_Bmap.Assign(Clipboard);
    St := 0;
    if Pat_Bmap.Height < Pat_Bmap.Width then
    begin
      Size := (Pat_Bmap.Height div 8) * 8;
      Pval := Pat_Bmap.Width div Size;
    end
    else begin
      Size := (Pat_Bmap.Width div 8) * 8;
      Pval := Pat_Bmap.Height div Size;
    end;
    St := 2;
  end;
end;

procedure TRei40_40.Button2Click(Sender: TObject);
begin
  //  动画的开始／结束
  St := St xor 1;
  NowP := 0;
end;

procedure TRei40_40.Button3Click(Sender: TObject);
begin
  //  缩放
  Fd := Fd xor 1;
  Image2.Canvas.Brush.Color := clBlack;
  Rect_D := Rect(0, 0, Image2.Width, Image2.Height);
  Image2.Canvas.FillRect(Rect_D);
end;

procedure TRei40_40.BitBtn1Click(Sender: TObject);
begin
  //  动画图案的缩小
  if Size > 8 then
  begin
    Size := Size - 8;
    Image2.Canvas.Brush.Color := clBlack;
    Rect_D := Rect(0, 0, Image2.Width, Image2.Height);
    Image2.Canvas.FillRect(Rect_D);
    Edit1.Text := ' ' + IntToStr(Size);
  end;
end;

procedure TRei40_40.BitBtn2Click(Sender: TObject);
begin
  //  动画图案的放大
  if (Size + 8 <= Pat_Bmap.Width) and (Size + 8 <= Pat_Bmap.Height) then
  begin
    Size := Size + 8;
    Edit1.Text := ' ' + IntToStr(Size);
    if Pval > (Pat_Bmap.Width div Size) * (Pat_Bmap.Height div Size) then
    begin
      Pval := (Pat_Bmap.Width div Size) * (Pat_Bmap.Height div Size);
      Edit2.Text := ' ' + IntToStr(Pval);
    end;
  end;
end;

procedure TRei40_40.BitBtn3Click(Sender: TObject);
begin
  //  减少动画图案的数量
  if Pval > 1 then
  begin
    Pval := Pval - 1;
    Edit2.Text := ' ' + IntToStr(Pval);
  end;
end;

procedure TRei40_40.BitBtn4Click(Sender: TObject);
begin
  //  增加动画图案的数量
  if Pval < (Pat_Bmap.Width div Size) * (Pat_Bmap.Height div Size) then
  begin
    Pval := Pval + 1;
    Edit2.Text := ' ' + IntToStr(Pval);
  end;
end;

procedure TRei40_40.ScrollBar1Change(Sender: TObject);
begin
  //  调整计时间隔值
  Timer1.Interval := ScrollBar1.Position;
  Edit3.Text := ' ' + IntToStr(Timer1.Interval);
end;

procedure TRei40_40.FormClose(Sender: TObject; var Action: TCloseAction);
begin
  //  将剪贴用的点阵图释放掉
  Pat_Bmap.Free;
end;

end.
