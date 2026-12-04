program Prei_27;

uses
  Forms,
  Rei_27 in 'REI_27.PAS' {Rei40_27};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_27, Rei40_27);
  Application.Run;
end.
